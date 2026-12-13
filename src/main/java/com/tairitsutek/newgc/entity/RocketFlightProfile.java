package com.tairitsutek.newgc.entity;

/**
 * 火箭上升段的速度与路程配置。
 *
 * <p>所有等级的火箭共用同一个上升路程，避免旧版 4500 格带来的长时间飞行。
 * 上升速度不是恒定的：刚点火时只有平均速度的约三分之一，随后逐渐加速到
 * 平均速度的两倍以上，因此画面会从“缓慢离地”自然过渡到“高速爬升”。</p>
 *
 * <p>速度表里的数值是整段上升的<b>平均</b>速度（格/秒）。{@link #ascentTicks(int)}
 * 用它换算总时长，{@link #ascentStep(int, int)} 再按加速曲线分配每一 tick 的路程。
 * 服务端和客户端使用同一条曲线，不会因为速度变化产生位置分歧。</p>
 */
public final class RocketFlightProfile {

    /** 当前速度表支持的最大等级；当前可获取的火箭仍只有一至三阶。 */
    public static final int MAX_TIER = 12;

    /** 所有火箭相对发射点需要爬升的距离（格）。 */
    public static final double ORBIT_CLIMB = 1200.0D;

    /**
     * 上升开始时的速度占平均速度的比例。
     * <p>
     * 0.35 表示第一秒的速度约为平均值的 35%，随后平滑加速；终点速度约为
     * 平均值的 230%。这个曲线既不会让火箭“粘”在发射台上，也能明显看到加速。
     */
    private static final double START_SPEED_FRACTION = 0.35D;

    /**
     * 一阶到十二阶的上升平均速度（格/秒）。
     * <p>
     * 25 → 115，保证每一阶都比上一阶更快，同时不会让低阶火箭显得像在原地爬。
     * 按当前 1200 格路程换算，一/二/三阶分别约 48.0 / 37.5 / 30.0 秒。
     */
    private static final double[] ASCENT_SPEED_BLOCKS_PER_SECOND = {
            25.0D, 32.0D, 40.0D, 48.0D, 56.0D, 64.0D,
            72.0D, 80.0D, 88.0D, 96.0D, 105.0D, 115.0D
    };

    private RocketFlightProfile() {
    }

    public static int clampTier(int tier) {
        return Math.max(1, Math.min(MAX_TIER, tier));
    }

    /** 指定等级的上升平均速度（格/秒）。 */
    public static double ascentSpeed(int tier) {
        return ASCENT_SPEED_BLOCKS_PER_SECOND[clampTier(tier) - 1];
    }

    /** 指定等级完成整段上升所需的 tick 数（按平均速度计算）。 */
    public static int ascentTicks(int tier) {
        double seconds = ORBIT_CLIMB / ascentSpeed(tier);
        return Math.max(1, (int) Math.ceil(seconds * 20.0D));
    }

    /** 指定等级的上升总路程；目前所有等级相同。 */
    public static double orbitClimb(int tier) {
        // tier 参数保留给未来“高阶火箭飞得更高”的调参需求。
        return ORBIT_CLIMB;
    }

    /**
     * 上升进度对应的已爬升比例（0→1）。
     * <p>
     * 采用“先慢后快”的三次曲线：f(0)=0，f(1)=1，起步斜率为
     * {@link #START_SPEED_FRACTION}，终点斜率为 3 - 2 × 该值。
     * 曲线对整段积分恰好为 1，因此按平均速度换算的总时长仍然准确。
     */
    public static double climbFraction(double progress) {
        double p = Math.max(0.0D, Math.min(1.0D, progress));
        return p * (START_SPEED_FRACTION + (1.0D - START_SPEED_FRACTION) * p * p);
    }

    /**
     * 上升第 {@code elapsedTicks} 个 tick 应前进的路程（沿机头方向）。
     * <p>
     * 进度以 {@link #ascentTicks(int)} 为分母。到达终点后返回终点速度对应的
     * 每 tick 路程，方便玩家在水平飞行或俯冲时继续保持高速，而不是突然停住。
     */
    public static double ascentStep(int tier, int elapsedTicks) {
        int totalTicks = ascentTicks(tier);
        double distance = orbitClimb(tier);
        if (elapsedTicks < 0) {
            elapsedTicks = 0;
        }
        if (elapsedTicks >= totalTicks) {
            double endSlope = 3.0D - 2.0D * START_SPEED_FRACTION;
            return distance * endSlope / totalTicks;
        }
        double from = climbFraction((double) elapsedTicks / totalTicks);
        double to = climbFraction((double) (elapsedTicks + 1) / totalTicks);
        return distance * (to - from);
    }
}
