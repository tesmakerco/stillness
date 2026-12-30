package com.tesmakerco.stillness;

/** The three kinds of session: how loud and how dark each is as it goes on, and what it starts with. No Android in it. */
enum Kind {
    MEDITATE("Meditate", "Ends with three soft bells", null, null, 10),
    WAKE("Wake up", "Starts dim and quiet, then grows brighter", "morning_light", "dawn", 10),
    BED("Bedtime", "Slowly fades to dark and silence, with no bells", "night_drift", "aurora", 30);

    /** The sound fades out over the last stretch, so the bells are heard on their own. */
    static final long FADE_MS = 8_000;
    private static final long MINUTE = 60_000;

    final String title;
    final String about;
    /** What choosing this kind picks for you, or null to leave the choice alone. */
    final String sound;
    final String scene;
    final int minutes;

    Kind(String title, String about, String sound, String scene, int minutes) {
        this.title = title;
        this.about = about;
        this.sound = sound;
        this.scene = scene;
        this.minutes = minutes;
    }

    float volume(SessionClock c, long now) {
        long left = c.left(now);
        return switch (this) {
            case MEDITATE -> part(left, FADE_MS);
            case WAKE -> (.12f + .88f * risen(c, now)) * part(left, FADE_MS);
            case BED -> (1f - .6f * settled(c, now)) * part(left, c.unlimited() ? 1 : Math.min(5 * MINUTE, c.total() / 4));
        };
    }

    /** How dark the picture is: 0 clear, 1 black. */
    float shade(SessionClock c, long now) {
        return switch (this) {
            case MEDITATE -> 0f;
            case WAKE -> .82f * (1f - risen(c, now));
            case BED -> c.finished(now) ? 1f : .92f * settled(c, now);
        };
    }

    private static float risen(SessionClock c, long now) {
        return part(c.played(now), Math.min(3 * MINUTE, c.unlimited() ? Long.MAX_VALUE : c.total() / 3));
    }

    private static float settled(SessionClock c, long now) {
        return part(c.played(now), c.unlimited() ? 30 * MINUTE : c.total() * 3 / 4);
    }

    private static float part(long done, long whole) {
        return Math.max(0f, Math.min(1f, done / (float) Math.max(1, whole)));
    }
}
