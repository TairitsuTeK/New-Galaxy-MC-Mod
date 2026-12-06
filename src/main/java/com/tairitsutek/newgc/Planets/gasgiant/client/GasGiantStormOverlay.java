package com.tairitsutek.newgc.Planets.gasgiant.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * 天王星 / 海王星风暴的全屏色调。
 * <p>
 * 与木星风暴的橙色滤镜对应：天王星是淡青色甲烷霾，海王星是深蓝色。
 * 只在风暴明显时叠加很低的透明度，并且每帧只做一次 fill，几乎不耗性能。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class GasGiantStormOverlay {

    private static final float SMOOTH = 0.03F;
    private static final float MIN_VISIBLE = 0.55F;
    private static final int MAX_ALPHA = 55;

    private static float uranusSmoothed = 0.0F;
    private static float neptuneSmoothed = 0.0F;

    private GasGiantStormOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            uranusSmoothed = 0.0F;
            neptuneSmoothed = 0.0F;
            return;
        }

        boolean inUranus = mc.level.dimension().equals(ModDimensions.URANUS_LEVEL_KEY);
        boolean inNeptune = mc.level.dimension().equals(ModDimensions.NEPTUNE_LEVEL_KEY);
        if (!inUranus && !inNeptune) {
            // 离开维度时不把残留色调带出去。
            uranusSmoothed = 0.0F;
            neptuneSmoothed = 0.0F;
            return;
        }

        float strength;
        float smoothed;
        int rgb;
        if (inUranus) {
            strength = GasGiantStormClientCache.getStrength(GasGiantStormClientCache.URANUS);
            uranusSmoothed += (strength - uranusSmoothed) * SMOOTH;
            smoothed = uranusSmoothed;
            rgb = 0xCFF2F7; // 淡青白色甲烷霾
        } else {
            strength = GasGiantStormClientCache.getStrength(GasGiantStormClientCache.NEPTUNE);
            neptuneSmoothed += (strength - neptuneSmoothed) * SMOOTH;
            smoothed = neptuneSmoothed;
            rgb = 0x3C63C8; // 深海蓝
        }

        if (Float.isNaN(smoothed)) {
            return;
        }
        if (smoothed < MIN_VISIBLE) {
            return;
        }

        float t = (smoothed - MIN_VISIBLE) / (2.5F - MIN_VISIBLE);
        t = Math.max(0.0F, Math.min(1.0F, t));
        int alpha = (int) (t * MAX_ALPHA);
        if (alpha <= 0) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        g.fill(0, 0, width, height, (alpha << 24) | rgb);
    }
}
