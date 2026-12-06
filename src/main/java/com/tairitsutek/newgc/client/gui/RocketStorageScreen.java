package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.menu.RocketStorageMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 火箭储物舱界面：9 格货物 + 燃料箱 + 玩家背包。 */
public class RocketStorageScreen extends StyledContainerScreen<RocketStorageMenu> {

    public RocketStorageScreen(RocketStorageMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected List<StatusArea> statusAreas() {
        int x = this.leftPos;
        int y = this.topPos;
        return List.of(new StatusArea(x + 30, y + 42, 14, 24,
                () -> List.of(
                        Component.translatable("gui.newgc.rocket.fuel_tank")
                                .withStyle(ChatFormatting.GOLD),
                        Component.translatable("gui.newgc.rocket.fuel_value",
                                menu.getFuel(), menu.getFuelCapacity()),
                        Component.translatable("gui.newgc.rocket.fuel_creative")
                                .withStyle(ChatFormatting.GRAY)
                ), null));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        for (int col = 0; col < 9; col++) {
            GcGui.slot(g, x + 8 + col * 18, y + 20);
        }
        // 燃料槽 + 右侧竖直燃料箱
        GcGui.slot(g, x + 8, y + 44);
        GcGui.capacitor(g, x + 30, y + 42, 14, 24,
                menu.getFuel(), menu.getFuelCapacity(), false);
        GcGui.inventory(g, x, y);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(this.font,
                Component.translatable("gui.newgc.rocket.fuel_tank").getString(),
                50, 46, GcGui.TEXT, false);
        g.drawString(this.font,
                Component.translatable("gui.newgc.rocket.fuel_value",
                        menu.getFuel(), menu.getFuelCapacity()).getString(),
                50, 58, GcGui.TEXT_MUTED, false);
    }
}

