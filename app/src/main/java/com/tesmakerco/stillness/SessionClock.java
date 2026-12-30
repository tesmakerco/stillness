package com.tesmakerco.stillness;

import java.util.Locale;

/** The session timer. Times are milliseconds from a clock that never jumps. No Android in it, so it is unit tested. */
final class SessionClock {
    /** Choices in minutes. UNLIMITED plays until stopped. */
    static final int UNLIMITED = 0;
    static final int[] CHOICES = {1, 2, 3, 4, 5, 10, 15, 20, 30, 45, 60, UNLIMITED};

    private final long total;
    private long played;
    private long since = -1;

    /** A length of 0 never ends. */
    SessionClock(long millis) {
        total = millis == UNLIMITED ? Long.MAX_VALUE : millis;
    }

    void run(long now) {
        if (since < 0) since = now;
    }

    void pause(long now) {
        if (since >= 0) played += Math.max(0, now - since);
        since = -1;
    }

    boolean running() {
        return since >= 0;
    }

    boolean unlimited() {
        return total == Long.MAX_VALUE;
    }

    long total() {
        return total;
    }

    long played(long now) {
        return played + (since >= 0 ? Math.max(0, now - since) : 0);
    }

    long left(long now) {
        return unlimited() ? Long.MAX_VALUE : Math.max(0, total - played(now));
    }

    boolean finished(long now) {
        return left(now) == 0;
    }

    /** The countdown, or for an unlimited session the time so far. */
    String digits(long now) {
        long s = unlimited() ? played(now) / 1000 : (left(now) + 999) / 1000;
        return s >= 3600
                ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    static String name(int minutes) {
        return minutes == UNLIMITED ? "Unlimited" : minutes == 60 ? "1 hour" : minutes + " min";
    }
}
