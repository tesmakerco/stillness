package com.tesmakerco.stillness;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.SystemClock;
import android.util.Log;
import android.view.Surface;

/** Shows one silent video on a surface for ever. The files have no B-frames and their last frame leads into the first. */
final class LoopVideo {
    private final AssetManager assets;
    private final String file;
    private final Surface surface;
    private final Runnable firstFrame;
    private final Runnable failed;
    private final Thread thread;
    private volatile boolean stop;

    LoopVideo(AssetManager assets, String file, Surface surface, Runnable firstFrame, Runnable failed) {
        this.assets = assets;
        this.file = file;
        this.surface = surface;
        this.firstFrame = firstFrame;
        this.failed = failed;
        thread = new Thread(this::play, "video-" + file);
        thread.start();
    }

    /** Returns once the surface is free for the next video. */
    void stop() {
        stop = true;
        try {
            thread.join(1_500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void play() {
        MediaExtractor in = new MediaExtractor();
        MediaCodec codec = null;
        try (AssetFileDescriptor fd = assets.openFd(file)) {
            in.setDataSource(fd);
            MediaFormat format = in.getTrackFormat(0);
            in.selectTrack(0);
            long frameNs = 1_000_000_000L / Math.max(1, format.getInteger(MediaFormat.KEY_FRAME_RATE, 60));
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format, surface, null, 0);
            codec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            long queued = 0;
            long start = 0;
            long shown = 0;
            while (!stop) {
                int i = codec.dequeueInputBuffer(0);
                if (i >= 0) {
                    int n = in.readSampleData(codec.getInputBuffer(i), 0);
                    if (n < 0) {
                        in.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                        n = in.readSampleData(codec.getInputBuffer(i), 0);
                        if (n < 0) throw new IllegalStateException("empty video");
                    }
                    codec.queueInputBuffer(i, 0, n, queued++ * frameNs / 1000, 0);
                    in.advance();
                }
                int o = codec.dequeueOutputBuffer(info, 4_000);
                if (o < 0) continue;
                long now = System.nanoTime();
                if (shown == 0) start = now;
                long due = start + shown * frameNs;
                if (now - due > 200_000_000L) { // fell behind: carry on from here, never race to catch up
                    start += now - due;
                    due = now;
                }
                while (!stop && due - System.nanoTime() > 20_000_000L) SystemClock.sleep(3);
                codec.releaseOutputBuffer(o, due);
                if (shown++ == 2) firstFrame.run();
            }
        } catch (Exception e) {
            Log.e("Stillness", "video " + file, e);
            if (!stop) failed.run();
        } finally {
            if (codec != null) codec.release();
            in.release();
        }
    }
}
