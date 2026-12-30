package com.tesmakerco.stillness;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Choose a kind of session, a scene, a sound and a time, then the scene fills the screen until the time is up.
 * While it plays: OK pauses, left and right change the scene, up and down change the sound, Back returns to the choices.
 */
public final class MainActivity extends Activity implements SurfaceHolder.Callback {
    private static final int[] PICTURES = {R.drawable.view_glow, R.drawable.view_sea, R.drawable.view_aurora, R.drawable.view_fire,
            R.drawable.view_silk, R.drawable.view_breath, R.drawable.view_deep, R.drawable.view_dawn};
    private static final long SHOW_MS = 4_000;
    private static final long PREVIEW_MS = 30_000;
    /** After the chime the room stays quiet and dim this long, then the choices come back and the TV may sleep. */
    private static final long REST_MS = 45_000;
    /** After bedtime the screen stays black this long, then the TV may sleep. */
    private static final long NIGHT_MS = 30 * 60_000;
    /** The package of one other app that is told how the timer goes. Empty: nobody. See the README. */
    private static final String COMPANION = "";
    /** The one on screen, for links that pause, resume or stop. Only touched on the main thread. */
    private static MainActivity live;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private final Runnable hideStatus = this::hideStatus;
    private final Runnable rested = this::showMenu;
    private final Runnable quiet = this::endPreview;
    private final Runnable dark = this::stopVideo;
    private final Runnable asleep = () -> getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    private SharedPreferences saved;
    private int sound;
    private int scene;
    private int time;
    private int kind;
    private Look look;
    private View[] kindChips;
    private View[] soundChips;
    private View[] sceneChips;
    private View[] timeChips;
    private TextView about;
    private SurfaceView surface;
    private boolean surfaceReady;
    private View curtain;
    private View shade;
    private View menu;
    private TextView begin;
    private LinearLayout panel;
    private TextView status;
    private TextView digits;
    private TextView hint;
    private String shownDigits;
    private LoopVideo video;
    private LoopSound player;
    private LoopSound chime;
    private SessionClock session;
    private Kind playing;
    private boolean ended;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private MediaSession media;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        saved = getSharedPreferences("choices", MODE_PRIVATE);
        sound = Library.find(Library.SOUNDS, saved.getString("sound_name", ""));
        scene = Library.find(Library.SCENES, saved.getString("scene_name", ""));
        time = Math.floorMod(saved.getInt("time", 5), SessionClock.CHOICES.length);
        kind = Math.floorMod(saved.getInt("kind", 0), Kind.values().length);
        audio = getSystemService(AudioManager.class);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setOnAudioFocusChangeListener(change -> {
                    // A voice or an alert over the top only silences the music for a moment: the timer keeps going.
                    if (player != null) player.hush(change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
                    if (change == AudioManager.AUDIOFOCUS_LOSS) {
                        endPreview();
                        pause();
                        if (chime != null) chime.stop();
                    }
                }, handler).build();
        media = new MediaSession(this, "Stillness");
        media.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { resume(); }
            @Override public void onPause() { pause(); }
            @Override public void onStop() { if (session != null) showMenu(); }
        }, handler);
        buildScreen();
        WindowInsetsController bars = getWindow().getInsetsController();
        if (bars != null) {
            bars.hide(WindowInsets.Type.systemBars());
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
        live = this;
        showMenu();
        boolean again = state != null || (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0;
        if (!again) open(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        open(intent);
    }

    /** A timer asked for by another app. It starts at once. */
    private void open(Intent intent) {
        Link link = Link.read(intent.getDataString());
        if (link == null || !link.verb.equals("timer")) return;
        if (link.sound != null) sound = Library.find(Library.SOUNDS, link.sound);
        int wanted = link.scene == null ? scene : Library.find(Library.SCENES, link.scene);
        if (wanted != scene) {
            scene = wanted;
            startVideo();
        }
        markAll();
        begin(Kind.MEDITATE, link.seconds * 1_000L);
    }

    /** Pause, resume or stop, if Stillness is playing. */
    static void obey(Link link) {
        if (live == null || live.session == null) return;
        switch (link.verb) {
            case "pause" -> live.pause();
            case "resume" -> live.resume();
            default -> live.showMenu();
        }
    }

    // ---- Screen

    private void buildScreen() {
        look = new Look(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        surface = new SurfaceView(this);
        surface.getHolder().addCallback(this);
        root.addView(surface);
        curtain = black(root);
        shade = black(root);
        shade.setAlpha(0f);
        menu = buildMenu();
        root.addView(menu, new FrameLayout.LayoutParams(-1, -1));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.BOTTOM);
        panel.setPadding(look.dp(56), look.dp(120), look.dp(56), look.dp(28));
        panel.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0x73000000, 0x33000000, 0}));
        status = shadowed(look.text("", 20, 500, Look.WHITE));
        status.setPadding(look.dp(3), 0, 0, look.dp(8));
        digits = shadowed(look.text("", 60, 250, Look.WHITE));
        digits.setFontFeatureSettings("tnum");
        hint = shadowed(look.text("", 14, 450, 0xCCFFFFFF));
        hint.setPadding(look.dp(3), look.dp(8), 0, 0);
        panel.addView(status);
        panel.addView(digits);
        panel.addView(hint);
        panel.setAlpha(0f);
        root.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(root);
        markAll();
    }

    private View buildMenu() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.BOTTOM);
        box.setPadding(0, 0, 0, look.dp(30));
        box.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xE6070A10, 0xB3070A10, 0x26070A10}));

        TextView title = look.text("Stillness", 38, 300, Look.WHITE);
        title.setLetterSpacing(-.01f);
        title.setPadding(look.dp(56), 0, 0, 0);
        box.addView(title);
        String[] kinds = new String[Kind.values().length];
        for (int i = 0; i < kinds.length; i++) kinds[i] = Kind.values()[i].title;
        kindChips = look.buttons(box, "Session", kinds, this::chooseKind);
        sceneChips = look.cards(box, "Scene", names(Library.SCENES), PICTURES, i -> { chooseScene(i); save(); });
        soundChips = look.buttons(box, "Sound", names(Library.SOUNDS), i -> { chooseSound(i); save(); preview(); });
        String[] times = new String[SessionClock.CHOICES.length];
        for (int i = 0; i < times.length; i++) times[i] = SessionClock.name(SessionClock.CHOICES[i]);
        timeChips = look.buttons(box, "Time", times, i -> { time = i; markAll(); save(); });

        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(look.dp(56), look.dp(16), look.dp(56), 0);
        begin = look.button("Begin", 18, 40, 13);
        begin.setFocusedByDefault(true);
        begin.setOnClickListener(v -> begin(Kind.values()[kind], SessionClock.CHOICES[time] * 60_000L));
        foot.addView(begin);
        about = look.text("", 15, 450, Look.SOFT);
        about.setPadding(look.dp(20), 0, 0, 0);
        foot.addView(about);
        foot.setClipToPadding(false);
        foot.setClipChildren(false);
        box.setClipChildren(false);
        box.setClipToPadding(false);
        box.addView(foot);
        return box;
    }

    private View black(FrameLayout root) {
        View view = new View(this);
        view.setBackgroundColor(Color.BLACK);
        root.addView(view);
        return view;
    }

    private TextView shadowed(TextView view) {
        view.setShadowLayer(look.dp(6), 0, look.dp(1), 0x80000000);
        return view;
    }

    private static String[] names(String[][] list) {
        String[] names = new String[list.length];
        for (int i = 0; i < names.length; i++) names[i] = list[i][1];
        return names;
    }

    private void markAll() {
        Look.mark(kindChips, kind);
        Look.mark(soundChips, sound);
        Look.mark(sceneChips, scene);
        Look.mark(timeChips, time);
        about.setText(Kind.values()[kind].about);
    }

    /** Words above the countdown. They go after a few seconds unless they are to stay; the countdown remains. */
    private void say(String words, String more, boolean stay) {
        handler.removeCallbacks(hideStatus);
        status.setText(words);
        hint.setText(more);
        hint.setVisibility(more.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        Look.fade(status, 1f, 250);
        Look.fade(hint, 1f, 250);
        Look.fade(panel, 1f, 250);
        if (!stay) handler.postDelayed(hideStatus, SHOW_MS);
    }

    private void hideStatus() {
        Look.fade(status, 0f, 700);
        Look.fade(hint, 0f, 700);
        // An unlimited session has nothing to count down, so the screen is left to the scene.
        if (session == null || session.unlimited()) Look.fade(panel, 0f, 700);
        else Look.fade(panel, playing == Kind.BED ? .55f : .85f, 700);
    }

    private void showDigits(String words) {
        if (words.equals(shownDigits)) return;
        shownDigits = words;
        digits.setText(words);
        digits.setVisibility(words.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---- Choices

    private void save() {
        saved.edit().putString("sound_name", Library.SOUNDS[sound][0]).putString("scene_name", Library.SCENES[scene][0])
                .putInt("time", time).putInt("kind", kind).apply();
    }

    /** Waking and bedtime bring a sound, scene and time that suit them. All can still be changed afterwards. */
    private void chooseKind(int index) {
        kind = index;
        Kind chosen = Kind.values()[kind];
        for (int i = 0; i < SessionClock.CHOICES.length; i++) if (SessionClock.CHOICES[i] == chosen.minutes) time = i;
        if (chosen.scene != null) chooseScene(Library.find(Library.SCENES, chosen.scene));
        if (chosen.sound != null) {
            chooseSound(Library.find(Library.SOUNDS, chosen.sound));
            preview();
        }
        markAll();
        save();
    }

    private void chooseSound(int index) {
        sound = Math.floorMod(index, Library.SOUNDS.length);
        markAll();
    }

    private void chooseScene(int index) {
        int next = Math.floorMod(index, Library.SCENES.length);
        if (next == scene && video != null) return;
        scene = next;
        markAll();
        startVideo();
    }

    /** In the menu, choosing a sound plays it so you can hear what you are picking. */
    private void preview() {
        startSound();
        handler.removeCallbacks(quiet);
        handler.postDelayed(quiet, PREVIEW_MS);
    }

    private void endPreview() {
        if (session == null) stopSounds();
    }

    // ---- Picture and sound

    private void startVideo() {
        if (!surfaceReady) return;
        stopVideo();
        curtain.animate().cancel();
        curtain.setAlpha(1f);
        LoopVideo[] mine = new LoopVideo[1];
        mine[0] = video = new LoopVideo(getAssets(), Library.SCENES[scene][0] + ".mp4", surface.getHolder().getSurface(),
                () -> handler.post(() -> { if (video == mine[0] && !ended) Look.fade(curtain, 0f, 1_200); }),
                () -> handler.post(() -> { if (video == mine[0]) cannotShow(); }));
    }

    /** A scene this screen cannot decode gives way to the first one, which plays anywhere. */
    private void cannotShow() {
        if (scene == 0 || ended) return;
        say(Library.SCENES[scene][1] + " can't play on this screen", "", false);
        chooseScene(0);
    }

    private void stopVideo() {
        if (video != null) video.stop();
        video = null;
    }

    private void startSound() {
        if (player != null) player.stop();
        player = null;
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        player = new LoopSound(getAssets(), Library.SOUNDS[sound][0] + ".flac", true);
    }

    private void stopSounds() {
        if (player != null) player.stop();
        if (chime != null) chime.stop();
        player = chime = null;
        audio.abandonAudioFocusRequest(focus);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        startVideo();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        stopVideo();
    }

    // ---- Session

    private void showMenu() {
        handler.removeCallbacks(rested);
        handler.removeCallbacks(tick);
        handler.removeCallbacks(quiet);
        handler.removeCallbacks(asleep);
        handler.removeCallbacks(dark);
        if (session != null && !ended) tellCompanion("stopped");
        session = null;
        if (ended) {
            ended = false;
            Look.fade(curtain, 0f, 1_200);
        }
        Look.fade(shade, 0f, 1_200);
        if (video == null) startVideo();
        stopSounds();
        tellSystem(PlaybackState.STATE_STOPPED);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.removeCallbacks(hideStatus);
        Look.fade(panel, 0f, 200);
        showDigits("");
        menu.setVisibility(View.VISIBLE);
        Look.fade(menu, 1f, 500);
        begin.post(begin::requestFocus);
    }

    /** Starts a session, in place of any that is running. */
    private void begin(Kind chosen, long millis) {
        handler.removeCallbacks(rested);
        handler.removeCallbacks(quiet);
        handler.removeCallbacks(asleep);
        handler.removeCallbacks(dark);
        if (chime != null) chime.stop();
        chime = null;
        if (ended) {
            Look.fade(curtain, 0f, 1_200);
            session = null;
        }
        ended = false;
        startSound();
        if (player == null) {
            showMenu();
            return;
        }
        playing = chosen;
        digits.setAlpha(1f);
        session = new SessionClock(millis);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        menu.animate().cancel();
        menu.animate().alpha(0f).setDuration(900).withEndAction(() -> {
            if (session != null) menu.setVisibility(View.GONE);
        }).start();
        if (video == null) startVideo();
        session.run(now());
        Look.fade(shade, playing.shade(session, now()), 1_500);
        tellSystem(PlaybackState.STATE_PLAYING);
        tellCompanion("running");
        showDigits(session.unlimited() ? "" : session.digits(now()));
        say(playing == Kind.MEDITATE ? soundName() : playing.title + "  ·  " + soundName(), "", false);
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private String soundName() {
        return Library.SOUNDS[sound][1];
    }

    private void tick() {
        if (session == null || ended) return;
        long now = now();
        if (session.finished(now)) {
            end();
            return;
        }
        if (player != null) player.level(playing.volume(session, now));
        if (session.played(now) > 1_600) {
            shade.animate().cancel();
            shade.setAlpha(playing.shade(session, now));
            if (playing == Kind.BED) digits.setAlpha(1f - .7f * shade.getAlpha());
        }
        if (!session.unlimited()) showDigits(session.digits(now));
        handler.postDelayed(tick, Math.max(20, Math.min(100, session.left(now))));
    }

    /** Time is up. Three slow bells ring, except at bedtime, which ends in the dark without a sound. */
    private void end() {
        ended = true;
        if (player != null) player.stop();
        player = null;
        tellSystem(PlaybackState.STATE_STOPPED);
        tellCompanion("finished");
        handler.removeCallbacks(hideStatus);
        showDigits("");
        if (playing == Kind.BED) {
            Look.fade(shade, 1f, 3_000);
            Look.fade(panel, 0f, 2_000);
            audio.abandonAudioFocusRequest(focus);
            handler.postDelayed(dark, 4_000);
            handler.postDelayed(asleep, NIGHT_MS);
            return;
        }
        chime = new LoopSound(getAssets(), "chime.flac", false);
        Look.fade(shade, 0f, 1_000);
        if (playing == Kind.MEDITATE) Look.fade(curtain, .72f, 5_000);
        say(playing == Kind.WAKE ? "Good morning" : "Your session is complete", "", true);
        handler.postDelayed(rested, REST_MS);
    }

    private void pause() {
        if (session == null || ended || !session.running()) return;
        session.pause(now());
        if (player != null) player.pause(true);
        tellSystem(PlaybackState.STATE_PAUSED);
        tellCompanion("paused");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showDigits(session.digits(now()));
        say("Paused", "OK to carry on  ·  Back to the menu", true);
    }

    private void resume() {
        if (session == null || ended || session.running()) return;
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        session.run(now());
        if (player != null) {
            player.hush(false);
            player.pause(false);
        }
        tellSystem(PlaybackState.STATE_PLAYING);
        tellCompanion("running");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (session.unlimited()) showDigits("");
        say(soundName(), "", false);
    }

    /** Tells the companion app on this TV how long is left, and nobody else. */
    private void tellCompanion(String state) {
        if (COMPANION.isEmpty()) return;
        long now = now();
        boolean unlimited = session.unlimited();
        sendBroadcast(new Intent("com.tesmakerco.stillness.STATE").setPackage(COMPANION).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
                .putExtra("state", state)
                .putExtra("total_ms", unlimited ? -1L : session.total())
                .putExtra("left_ms", unlimited ? -1L : session.left(now))
                .putExtra("ends_at_ms", state.equals("running") && !unlimited ? System.currentTimeMillis() + session.left(now) : 0L));
    }

    private void tellSystem(int state) {
        media.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP)
                .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build());
        media.setActive(state != PlaybackState.STATE_STOPPED);
    }

    private static long now() {
        return SystemClock.elapsedRealtime();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean ours = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER
                || key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
                || key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                || key == KeyEvent.KEYCODE_MEDIA_PLAY || key == KeyEvent.KEYCODE_MEDIA_PAUSE || key == KeyEvent.KEYCODE_MEDIA_STOP;
        if (session == null || !ours) return super.dispatchKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return true;
        if (ended || key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_MEDIA_STOP) {
            showMenu();
            return true;
        }
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                chooseScene(scene + (key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1));
                if (session.running()) say(Library.SCENES[scene][1], "", false);
            }
            case KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (!session.running()) return true;
                chooseSound(sound + (key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1));
                startSound();
                say(soundName(), "", false);
            }
            case KeyEvent.KEYCODE_MEDIA_PLAY -> resume();
            case KeyEvent.KEYCODE_MEDIA_PAUSE -> pause();
            default -> {
                if (session.running()) pause(); else resume();
            }
        }
        return true;
    }

    /** Leaving the app ends the session, so nothing plays on behind another app or a sleeping TV. */
    @Override
    protected void onStop() {
        super.onStop();
        showMenu();
    }

    @Override
    protected void onDestroy() {
        if (live == this) live = null;
        stopSounds();
        stopVideo();
        media.release();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
