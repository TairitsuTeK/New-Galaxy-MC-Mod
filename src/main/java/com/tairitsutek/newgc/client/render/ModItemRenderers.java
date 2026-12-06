package com.tairitsutek.newgc.client.render;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.block.MachinesBlock;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.NotNull;

/** 为四种火箭物品注册 GC 风格的 3D 物品渲染。 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class ModItemRenderers {

    private static final IClientItemExtensions ROCKET_EXTENSIONS = new IClientItemExtensions() {
        private RocketItemRenderer renderer;

        @Override
        public @NotNull BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
                this.renderer = new RocketItemRenderer();
            }
            return this.renderer;
        }
    };

    private ModItemRenderers() {
    }

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(ROCKET_EXTENSIONS,
                MachinesBlock.ROCKET_ITEM.get(),
                MachinesBlock.TIER2_ROCKET_ITEM.get(),
                MachinesBlock.TIER3_ROCKET_ITEM.get(),
                MachinesBlock.TIER4_ROCKET_ITEM.get());
    }
}
