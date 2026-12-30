package com.tesmakerco.stillness;

/** What there is to hear and see: file name, then the name on screen. */
final class Library {
    static final String[][] SOUNDS = {
            {"warm_pads", "Warm pads"}, {"soft_piano", "Soft piano"}, {"singing_bowls", "Singing bowls"}, {"deep_drone", "Deep drone"},
            {"night_drift", "Night drift"}, {"morning_light", "Morning light"},
            {"gentle_rain", "Gentle rain"}, {"ocean_waves", "Ocean waves"}, {"forest_stream", "Forest stream"},
            {"waterfall", "Waterfall"}, {"night_crickets", "Night crickets"}, {"fireplace", "Fireplace"}, {"dawn_birds", "Dawn birds"}};
    static final String[][] SCENES = {
            {"glow", "Golden light"}, {"sea", "Sunset sea"}, {"aurora", "Northern lights"}, {"fire", "Fireplace"},
            {"silk", "Flowing colour"}, {"breath", "Breathing light"}, {"deep", "Under the sea"}, {"dawn", "Misty mountains"}};

    /** Where a name is in a list, or 0 when it is not there. */
    static int find(String[][] list, String name) {
        for (int i = 0; i < list.length; i++) if (list[i][0].equals(name)) return i;
        return 0;
    }

    static boolean has(String[][] list, String name) {
        return list[find(list, name)][0].equals(name);
    }

    private Library() {}
}
