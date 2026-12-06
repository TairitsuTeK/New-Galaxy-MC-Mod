package com.tairitsutek.newgc.client.jei;

/** JEI 中机器配方的循环动画，不显示任何数值文字。 */
public final class JeiMachineAnimation {

    private static final long ENERGY_STEP_MS = 450L;
    private static final long PROGRESS_PERIOD_MS = 1800L;

    private JeiMachineAnimation() {
    }

    /** 满电 → 75% → 50% → 25% → 0% → 满电，循环。 */
    public static int energy(int max) {
        if (max <= 0) {
            return 0;
        }
        long step = (System.currentTimeMillis() / ENERGY_STEP_MS) % 5L;
        return switch ((int) step) {
            case 0 -> max;
            case 1 -> max * 3 / 4;
            case 2 -> max / 2;
            case 3 -> max / 4;
            default -> 0;
        };
    }

    /** 0 → 满进度，循环。 */
    public static int progress(int max) {
        if (max <= 0) {
            return 0;
        }
        long phase = System.currentTimeMillis() % PROGRESS_PERIOD_MS;
        return (int) (max * (phase / (double) PROGRESS_PERIOD_MS));
    }
}
