package com.tairitsutek.newgc.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.client.render.OxygenMaskGlassLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 给原版玩家渲染器添加玻璃面罩层。 */
@SuppressWarnings("removal")
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class GearRenderEvents {

    private GearRenderEvents() {
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new OxygenMaskGlassLayer(renderer));
            }
        }
    }
}
