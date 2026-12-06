package com.tairitsutek.newgc.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.network.OpenGearPacket;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 在玩家背包界面中按 G 打开银河装备栏。 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class GearClientEvents {

    private GearClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen
                || event.getScreen() instanceof CreativeModeInventoryScreen)) {
            return;
        }
        if (KeyBindings.OPEN_GEAR.matches(event.getKeyCode(), event.getScanCode())) {
            PacketDistributor.sendToServer(new OpenGearPacket());
        }
    }
}
