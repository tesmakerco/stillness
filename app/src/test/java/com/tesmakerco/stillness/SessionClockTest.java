package com.tesmakerco.stillness;

import static org.junit.Assert.*;

import org.junit.Test;

public class SessionClockTest {
    private static SessionClock minutes(int n) {
        return new SessionClock(n * 60_000L);
    }

    @Test public void endsExactlyOnTime() {
        SessionClock c = minutes(1);
        c.run(500);
        assertFalse(c.finished(60_499));
        assertTrue(c.finished(60_500));
    }

    @Test public void pausedTimeDoesNotCount() {
        SessionClock c = minutes(2);
        c.run(0);
        c.pause(30_000);
        assertEquals(90_000, c.left(9_000_000));
        c.run(9_000_000);
        c.run(9_010_000); // a second start changes nothing
        assertEquals(70_000, c.left(9_020_000));
    }

    @Test public void unlimitedNeverEndsOrFades() {
        SessionClock c = minutes(SessionClock.UNLIMITED);
        c.run(0);
        long year = 365L * 24 * 3600 * 1000;
        assertFalse(c.finished(year));
        assertEquals(1f, Kind.MEDITATE.volume(c, year), 0);
        assertTrue(Kind.BED.volume(c, year) > .3f);
        assertEquals(1f, Kind.WAKE.volume(c, year), 0);
        assertEquals("1:01:01", c.digits(3_661_000));
    }

    @Test public void meditationFadesOnlyAtTheEnd() {
        SessionClock c = minutes(1);
        c.run(0);
        assertEquals(1f, Kind.MEDITATE.volume(c, 52_000), 0);
        assertEquals(.5f, Kind.MEDITATE.volume(c, 56_000), .001);
        assertEquals(0f, Kind.MEDITATE.volume(c, 60_000), 0);
        assertEquals(0f, Kind.MEDITATE.shade(c, 60_000), 0);
    }

    @Test public void wakingGrowsLouderAndBrighter() {
        SessionClock c = minutes(10);
        c.run(0);
        assertEquals(.12f, Kind.WAKE.volume(c, 0), .001);
        assertEquals(.82f, Kind.WAKE.shade(c, 0), .001);
        assertEquals(1f, Kind.WAKE.volume(c, 180_000), .001);
        assertEquals(0f, Kind.WAKE.shade(c, 180_000), .001);
    }

    @Test public void bedtimeNeverGetsLouderOrBrighterAndEndsBlack() {
        for (int m : SessionClock.CHOICES) {
            SessionClock c = minutes(m);
            c.run(0);
            float loud = 2;
            float dark = -1;
            for (long t = 0; t <= 3_600_000; t += 1_000) {
                assertTrue(Kind.BED.volume(c, t) <= loud);
                assertTrue(Kind.BED.shade(c, t) >= dark);
                loud = Kind.BED.volume(c, t);
                dark = Kind.BED.shade(c, t);
            }
            if (m != 0) {
                assertEquals(0f, loud, 0);
                assertEquals(1f, dark, 0);
            }
        }
    }

    @Test public void digits() {
        SessionClock c = minutes(60);
        assertEquals("1:00:00", c.digits(0));
        c.run(0);
        assertEquals("59:59", c.digits(1_000));
        assertEquals("0:01", c.digits(3_599_500));
        assertEquals("1 min", SessionClock.name(1));
        assertEquals("1 hour", SessionClock.name(60));
    }

    @Test public void offersOneToFiveAnHourAndUnlimited() {
        assertArrayEquals(new int[]{1, 2, 3, 4, 5, 10, 15, 20, 30, 45, 60, 0}, SessionClock.CHOICES);
    }
}
