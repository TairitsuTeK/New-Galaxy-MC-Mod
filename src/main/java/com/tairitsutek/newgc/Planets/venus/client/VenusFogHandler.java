package com.tairitsutek.newgc.Planets.venus.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public class VenusFogHandler {

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!mc.level.dimension().equals(ModDimensions.VENUS_LEVEL_KEY)) return;
        // 只改地形雾；天空雾保持原版 FOG_SKY 参数，天空地平线才会像原版一样平滑。
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;

        event.setNearPlaneDistance(6f);
        event.setFarPlaneDistance(64f);
        event.setCanceled(true);
    }
}