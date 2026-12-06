package com.tairitsutek.newgc.entity;

/**
 * 火箭上升段的速度与路程配置。
 *
 * <p>所有等级的火箭共用同一个更短的上升路程，避免旧版 4500 格带来的长时间飞行；
 * 等级越高，上升速度越快，因此到达轨道的时间越短。速度表已经预留到 12 阶，
 * 后续新增四阶及以上火箭时只需要扩展物品、渲染和航线规则，不必再改这里。</p>
 *
 * <p>速度单位：格/秒（blocks per second）。{@link #ascentTicks(int)} 会把速度换算成
 * 服务端与客户端共用的 tick 数。</p>
 */
public final class RocketFlightProfile {

    /** 当前速度表支持的最大等级；当前可获取的火箭仍只有一至三阶。 */
    public static final int MAX_TIER = 12;

    /** 所有火箭相对发射点需要爬升的距离（格）。由旧版 4500 格缩短而来。 */
    public static final double ORBIT_CLIMB = 1200.0D;

    /**
     * 一阶到十二阶的上升速度（格/秒）。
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

    /** 指定等级的上升速度（格/秒）。 */
    public static double ascentSpeed(int tier) {
        return ASCENT_SPEED_BLOCKS_PER_SECOND[clampTier(tier) - 1];
    }

    /** 指定等级完成整段上升所需的 tick 数。 */
    public static int ascentTicks(int tier) {
        double seconds = ORBIT_CLIMB / ascentSpeed(tier);
        return Math.max(1, (int) Math.ceil(seconds * 20.0D));
    }

    /** 指定等级的上升总路程；目前所有等级相同。 */
    public static double orbitClimb(int tier) {
        // tier 参数保留给未来“高阶火箭飞得更高”的调参需求。
        return ORBIT_CLIMB;
    }
}
