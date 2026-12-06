package com.tairitsutek.newgc.Planets.gasgiant.client;

/**
 * 天王星 / 海王星风暴的客户端缓存。
 * <p>
 * 只保存服务端同步来的值，不参与模拟；粒子与未来的 HUD 都从这里读取。
 */
public final class GasGiantStormClientCache {

    public enum Phase {
        CALM, RISING, PEAK, SUDDEN, FALLING
    }

    public static final int URANUS = 0;
    public static final int NEPTUNE = 1;

    private static final int PLANET_COUNT = 2;

    private static final int[] PHASE = new int[PLANET_COUNT];
    private static final int[] PHASE_TIMER = new int[PLANET_COUNT];
    private static final float[] STRENGTH = new float[PLANET_COUNT];

    private GasGiantStormClientCache() {
    }

    public static void set(int planet, int phaseOrdinal, int phaseTimer, float strength) {
        if (planet < 0 || planet >= PLANET_COUNT) {
            return;
        }
        PHASE[planet] = phaseOrdinal;
        PHASE_TIMER[planet] = phaseTimer;
        STRENGTH[planet] = strength;
    }

    public static Phase getPhase(int planet) {
        if (planet < 0 || planet >= PLANET_COUNT) {
            return Phase.CALM;
        }
        Phase[] values = Phase.values();
        int index = Math.max(0, Math.min(values.length - 1, PHASE[planet]));
        return values[index];
    }

    public static int getPhaseTimer(int planet) {
        if (planet < 0 || planet >= PLANET_COUNT) {
            return 0;
        }
        return PHASE_TIMER[planet];
    }

    public static float getStrength(int planet) {
        if (planet < 0 || planet >= PLANET_COUNT) {
            return 0.0F;
        }
        float value = STRENGTH[planet];
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(2.5F, value));
    }
}
