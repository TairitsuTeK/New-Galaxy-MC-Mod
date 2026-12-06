package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.menu.EnergyCellMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 能量电池界面：只有一个大号能量显示条。 */
public class EnergyCellScreen extends StyledContainerScreen<EnergyCellMenu> {

    public EnergyCellScreen(EnergyCellMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected List<StatusArea> statusAreas() {
        int x = this.leftPos;
        int y = this.topPos;
        return List.of(new StatusArea(x + 62, y + 16, 52, 52,
                () -> SolidFuelGeneratorScreen.energyTooltip(
                        menu.getEnergyStored(), menu.getMaxEnergyStored()), null));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        GcGui.capacitor(g, x + 64, y + 18, 48, 48,
                menu.getEnergyStored(), menu.getMaxEnergyStored(), false);
        GcGui.inventory(g, x, y);
    }
}
