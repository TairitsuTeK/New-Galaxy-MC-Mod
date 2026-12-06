package com.tairitsutek.newgc.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.entity.RocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 乘坐火箭时的“拉远视角”效果。
 * <p>
 * 模仿原版速度/迅捷效果带来的视野（FOV）变化：上升、轨道和漂流阶段把视野
 * 平滑扩大，让玩家感觉火箭正在高速冲刺，但<b>不</b>施加任何速度或跳跃提升效果。
 * <p>
 * 平滑在客户端 tick 里完成，而不是在 {@code ComputeFov} 事件里，
 * 因为同一帧会触发多次（地形 + 手部），在事件里累加会导致 FOV 抖动。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class RocketFovController {

    /** 上升阶段的基础额外视野。 */
    private static final double ASCENT_BASE_BONUS = 18.0D;
    /** 上升过程中额外叠加的视野（按飞行进度 0→1）。 */
    private static final double ASCENT_RAMP_BONUS = 22.0D;
    /** 进入轨道/漂流后的额外视野。 */
    private static final double ORBIT_BONUS = 45.0D;
    private static final double DRIFT_BONUS = 50.0D;
    private static final double DESCENT_BONUS = 40.0D;
    private static final double COUNTDOWN_BONUS = 8.0D;

    /** 最终 FOV 上限，避免极端设置下画面严重鱼眼。 */
    private static final double MAX_FOV = 120.0D;

    /** 每 tick 的平滑速度（0.08 ≈ 约 0.6 秒到位）。 */
    private static final double SMOOTHING = 0.08D;

    private static double smoothedBonus = 0.0D;

    private RocketFovController() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        double target = 0.0D;

        if (mc.player != null && mc.player.getVehicle() instanceof RocketEntity rocket) {
            target = switch (rocket.getState()) {
                case RocketEntity.STATE_COUNTDOWN -> COUNTDOWN_BONUS;
                case RocketEntity.STATE_ASCENT ->
                        ASCENT_BASE_BONUS + ASCENT_RAMP_BONUS * rocket.getFlightProgress(1.0F);
                case RocketEntity.STATE_ORBIT -> ORBIT_BONUS;
                case RocketEntity.STATE_DRIFT -> DRIFT_BONUS;
                case RocketEntity.STATE_DESCENT -> DESCENT_BONUS;
                default -> 0.0D;
            };
        }

        smoothedBonus = Mth.lerp(SMOOTHING, smoothedBonus, target);
        if (Math.abs(smoothedBonus) < 0.01D) {
            smoothedBonus = 0.0D;
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (smoothedBonus <= 0.0D) {
            return;
        }
        event.setFOV(Math.min(MAX_FOV, event.getFOV() + smoothedBonus));
    }
}
