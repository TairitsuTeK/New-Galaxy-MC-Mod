package com.tairitsutek.newgc.Moons.titan.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 土卫六的浓雾层。
 * <p>
 * 地表附近使用比原版更近的雾距离，让橙色大气真正包裹地形；随着高度
 * 上升，雾距离平滑过渡回原版数值，避免出现“雾突然消失”的硬边界，
 * 高空之后交给 {@link TitanSky} 和高空天空渲染。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class TitanFogHandler {

    /** 地表浓雾参数。 */
    private static final float SURFACE_NEAR = 16.0F;
    private static final float SURFACE_FAR = 160.0F;

    /** 这一段高度内，雾距离从地表值平滑过渡回原版值。 */
    private static final double FADE_START_Y = 180.0D;
    private static final double FADE_END_Y = 280.0D;

    private TitanFogHandler() {
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (!mc.level.dimension().equals(ModDimensions.TITAN_LEVEL_KEY)) {
            return;
        }
        // 只改地形雾；天空雾保持原版 FOG_SKY 参数，让天空圆盘的地平线渐变和原版一致。
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }

        // 1 = 完全使用原版雾，0 = 完全使用地表浓雾。
        float t = (float) Mth.clamp(
                (mc.player.getY() - FADE_START_Y) / (FADE_END_Y - FADE_START_Y),
                0.0D, 1.0D);
        t = t * t * (3.0F - 2.0F * t);
        if (t >= 1.0F) {
            return;
        }

        // 在两个雾距离之间插值，而不是在高空突然取消这层雾，
        // 这样上升过程中不会出现一圈明显的“雾的边界”。
        event.setNearPlaneDistance(Mth.lerp(t, SURFACE_NEAR, event.getNearPlaneDistance()));
        event.setFarPlaneDistance(Mth.lerp(t, SURFACE_FAR, event.getFarPlaneDistance()));
        event.setCanceled(true);
    }
}
