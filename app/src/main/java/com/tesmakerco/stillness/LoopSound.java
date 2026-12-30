package com.tesmakerco.stillness;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.SystemClock;
import android.util.Log;

import java.nio.ByteBuffer;

/** Plays one FLAC from the APK, looping with no gap: the decoder is never told the file ended. */
final class LoopSound {
    private static final long FADE_MS = 1_800;

    private final AssetManager assets;
    private final String file;
    private final boolean loop;
    private volatile boolean stop;
    private volatile boolean paused;
    private volatile boolean hushed;
    private volatile float level = 1f;

    LoopSound(AssetManager assets, String file, boolean loop) {
        this.assets = assets;
        this.file = file;
        this.loop = loop;
        new Thread(this::play, "sound-" + file).start();
    }

    void level(float value) {
        level = value;
    }

    void pause(boolean value) {
        paused = value;
    }

    /** Silent for a moment while another app speaks. The music carries on underneath. */
    void hush(boolean value) {
        hushed = value;
    }

    /** Fades out, then frees everything. */
    void stop() {
        stop = true;
    }

    private void play() {
        MediaExtractor in = new MediaExtractor();
        MediaCodec codec = null;
        AudioTrack track = null;
        try (AssetFileDescriptor fd = assets.openFd(file)) {
            in.setDataSource(fd);
            MediaFormat format = in.getTrackFormat(0);
            in.selectTrack(0);
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format, null, null, 0);
            codec.start();
            int rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(Math.max(min, rate * 4 / 3)).build();
            track.setVolume(0f);
            track.play();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            float gain = loop ? 0f : 1f;
            long last = SystemClock.elapsedRealtime();
            boolean fed = false;
            while (true) {
                long now = SystemClock.elapsedRealtime();
                float step = (now - last) / (float) FADE_MS;
                last = now;
                float goal = stop || paused || hushed ? 0f : 1f;
                gain = goal > gain ? Math.min(goal, gain + step) : Math.max(goal, gain - step);
                track.setVolume(gain * gain * level);
                if (stop && gain == 0f) break;
                if (paused && gain == 0f) {
                    track.pause();
                    while (paused && !stop) SystemClock.sleep(40);
                    if (stop) break;
                    track.play();
                    last = SystemClock.elapsedRealtime();
                }
                if (!fed) {
                    int i = codec.dequeueInputBuffer(5_000);
                    if (i >= 0) {
                        int n = in.readSampleData(codec.getInputBuffer(i), 0);
                        if (n < 0 && loop) {
                            in.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                            n = in.readSampleData(codec.getInputBuffer(i), 0);
                        }
                        if (n < 0) {
                            codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            fed = true;
                        } else {
                            codec.queueInputBuffer(i, 0, n, 0, 0);
                            in.advance();
                        }
                    }
                }
                int o = codec.dequeueOutputBuffer(info, 5_000);
                if (o >= 0) {
                    ByteBuffer pcm = codec.getOutputBuffer(o);
                    pcm.position(info.offset).limit(info.offset + info.size);
                    int wrote = track.write(pcm, info.size, AudioTrack.WRITE_BLOCKING);
                    codec.releaseOutputBuffer(o, false);
                    if (wrote < 0) break;
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        track.stop();
                        SystemClock.sleep(500);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            Log.e("Stillness", "sound " + file, e);
        } finally {
            if (codec != null) codec.release();
            if (track != null) track.release();
            in.release();
        }
    }
}
