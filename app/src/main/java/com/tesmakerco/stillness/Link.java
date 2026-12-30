package com.tesmakerco.stillness;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The links other apps may open: stillness://timer?seconds=600[&sound=NAME][&scene=NAME], stillness://pause, resume and stop.
 * Anything not exactly like that is null. No Android in it, so it is unit tested.
 */
final class Link {
    static final int LONGEST = 12 * 3600;
    private static final Pattern PLAIN = Pattern.compile("stillness://(pause|resume|stop)/?");
    private static final Pattern TIMER = Pattern.compile("stillness://timer/?\\?([a-z0-9_=&]{1,100})");
    private static final Pattern PAIR = Pattern.compile("(seconds|sound|scene)=([a-z0-9_]{1,20})");

    final String verb;
    /** 0 is unlimited. */
    final int seconds;
    final String sound;
    final String scene;

    private Link(String verb, int seconds, String sound, String scene) {
        this.verb = verb;
        this.seconds = seconds;
        this.sound = sound;
        this.scene = scene;
    }

    static Link read(String words) {
        if (words == null || words.length() > 150) return null;
        Matcher plain = PLAIN.matcher(words);
        if (plain.matches()) return new Link(plain.group(1), 0, null, null);
        Matcher timer = TIMER.matcher(words);
        if (!timer.matches()) return null;
        String seconds = null;
        String sound = null;
        String scene = null;
        for (String part : timer.group(1).split("&", -1)) {
            Matcher pair = PAIR.matcher(part);
            if (!pair.matches()) return null;
            String value = pair.group(2);
            switch (pair.group(1)) {
                case "seconds" -> {
                    if (seconds != null || !value.matches("[0-9]{1,5}")) return null;
                    seconds = value;
                }
                case "sound" -> {
                    if (sound != null || !Library.has(Library.SOUNDS, value)) return null;
                    sound = value;
                }
                default -> {
                    if (scene != null || !Library.has(Library.SCENES, value)) return null;
                    scene = value;
                }
            }
        }
        if (seconds == null) return null;
        int length = Integer.parseInt(seconds);
        if (length != 0 && (length < 5 || length > LONGEST)) return null;
        return new Link("timer", length, sound, scene);
    }
}
