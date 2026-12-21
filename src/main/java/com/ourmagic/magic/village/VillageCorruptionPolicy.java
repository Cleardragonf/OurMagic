package com.ourmagic.magic.village;

/** Pure balance rules; one pressure update per loaded census. */
public final class VillageCorruptionPolicy {
    private VillageCorruptionPolicy() {}
    public static final int MAX = 1000;
    public static int advance(int pressure, int population, int threats, boolean warded) {
        int growth = Math.min(8, Math.max(0, population) / 10)
            + Math.min(12, Math.max(0, threats) * 2);
        return Math.max(0, Math.min(MAX, Math.max(0, Math.min(MAX, pressure))
            + (warded ? -8 : growth - 1)));
    }
    public static int stage(int pressure) {
        return pressure >= 800 ? 3 : pressure >= 500 ? 2 : pressure >= 250 ? 1 : 0;
    }
    public static int waveSize(int population, int stage) {
        return Math.min(12, Math.max(1, Math.max(0, population) / 10 + Math.max(0, Math.min(3, stage))));
    }
}
