package com.tesmakerco.stillness;

import static org.junit.Assert.*;

import org.junit.Test;

public class LinkTest {
    @Test public void readsATimer() {
        Link l = Link.read("stillness://timer?seconds=600");
        assertEquals("timer", l.verb);
        assertEquals(600, l.seconds);
        assertNull(l.sound);
        l = Link.read("stillness://timer?scene=glow&seconds=0&sound=warm_pads");
        assertEquals(0, l.seconds);
        assertEquals("warm_pads", l.sound);
        assertEquals("glow", l.scene);
        assertNotNull(Link.read("stillness://timer?seconds=5"));
        assertNotNull(Link.read("stillness://timer?seconds=43200"));
    }

    @Test public void readsTheThreePlainWords() {
        for (String w : new String[]{"pause", "resume", "stop"}) assertEquals(w, Link.read("stillness://" + w).verb);
    }

    @Test public void refusesEverythingElse() {
        for (String bad : new String[]{null, "", "stillness://", "stillness://timer", "stillness://timer?", "stillness://timer?seconds=",
                "stillness://timer?seconds=4", "stillness://timer?seconds=43201", "stillness://timer?seconds=-5", "stillness://timer?seconds=99999999999",
                "stillness://timer?seconds=60&seconds=70", "stillness://timer?seconds=60&", "stillness://timer?seconds=60&name=tea",
                "stillness://timer?seconds=60&sound=../x", "stillness://timer?seconds=60&sound=nothing", "stillness://timer?seconds=60&scene=fall",
                "stillness://timer?sound=warm_pads", "stillness://stop?now=1", "stillness://STOP", "https://timer?seconds=60", "stillness://stop\n",
                "stillness://timer?seconds=60#x", "stillness://timer?seconds=\u0661\u0662"})
            assertNull(String.valueOf(bad), Link.read(bad));
    }

    @Test public void everyKindStartsWithThingsThatExist() {
        for (Kind k : Kind.values()) {
            assertTrue(k.sound == null || Library.has(Library.SOUNDS, k.sound));
            assertTrue(k.scene == null || Library.has(Library.SCENES, k.scene));
        }
    }
}
