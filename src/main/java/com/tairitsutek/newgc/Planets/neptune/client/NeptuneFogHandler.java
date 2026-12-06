package com.tairitsutek.newgc.Planets.neptune.client;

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
 * 海王星的地形雾。
 * <p>
 * 与土卫六/金星一致：只修改 {@link FogRenderer.FogMode#FOG_TERRAIN}，
 * 天空雾保留原版 {@code FOG_SKY} 参数，天空圆盘的地平线才能和原版一样平滑。
 * 海王星风速是太阳系之最，因此雾比天王星更浓一些。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class NeptuneFogHandler {

    private static final float SURFACE_NEAR = 22.0F;
    private static final float SURFACE_FAR = 170.0F;

    private static final double FADE_START_Y = 180.0D;
    private static final double FADE_END_Y = 280.0D;

    private NeptuneFogHandler() {
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (!mc.level.dimension().equals(ModDimensions.NEPTUNE_LEVEL_KEY)) {
            return;
        }
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }

        float t = (float) Mth.clamp(
                (mc.player.getY() - FADE_START_Y) / (FADE_END_Y - FADE_START_Y),
                0.0D, 1.0D);
        t = t * t * (3.0F - 2.0F * t);
        if (t >= 1.0F) {
            return;
        }

        event.setNearPlaneDistance(Mth.lerp(t, SURFACE_NEAR, event.getNearPlaneDistance()));
        event.setFarPlaneDistance(Mth.lerp(t, SURFACE_FAR, event.getFarPlaneDistance()));
        event.setCanceled(true);
    }
}
