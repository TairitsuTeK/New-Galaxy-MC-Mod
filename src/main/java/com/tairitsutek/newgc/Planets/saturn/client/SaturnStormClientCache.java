package com.tairitsutek.newgc.Planets.saturn.client;

public final class SaturnStormClientCache {

    public enum Phase {
        CALM, RISING, PEAK, SUDDEN, FALLING
    }

    private static int phaseOrdinal = Phase.CALM.ordinal();
    private static int phaseTimer = 0;
    private static float stormStrength = 0f;

    private SaturnStormClientCache() {
    }

    public static void set(int ordinal, int timer, float strength) {
        phaseOrdinal = ordinal;
        phaseTimer = timer;
        stormStrength = strength;
    }

    public static Phase getPhase() {
        Phase[] values = Phase.values();
        int index = Math.max(0, Math.min(values.length - 1, phaseOrdinal));
        return values[index];
    }

    public static int getPhaseTimer() {
        return phaseTimer;
    }

    public static float getStormStrength() {
        return stormStrength;
    }
}
