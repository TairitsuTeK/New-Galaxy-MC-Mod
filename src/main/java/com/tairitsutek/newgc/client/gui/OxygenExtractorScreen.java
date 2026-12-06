package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.menu.OxygenExtractorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 氧气制造机界面：仅显示能量和氧气储量。 */
public class OxygenExtractorScreen extends StyledContainerScreen<OxygenExtractorMenu> {

    public OxygenExtractorScreen(OxygenExtractorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected List<StatusArea> statusAreas() {
        int x = this.leftPos;
        int y = this.topPos;
        return List.of(
                new StatusArea(x + 8, y + 18, 18, 50,
                        () -> SolidFuelGeneratorScreen.energyTooltip(
                                menu.getEnergyStored(), menu.getMaxEnergyStored()), null),
                new StatusArea(x + 148, y + 18, 18, 50,
                        () -> List.of(
                                Component.translatable("gui.newgc.machine.oxygen")
                                        .withStyle(ChatFormatting.AQUA),
                                Component.translatable("gui.newgc.machine.oxygen_value",
                                        menu.getOxygenBuffer(), menu.getOxygenBufferMax()),
                                Component.translatable("gui.newgc.machine.rate_value",
                                        menu.getCurrentRate(), menu.getPlantMultiplier())),
                        null)
        );
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        GcGui.slot(g, x + 80, y + 35);
        GcGui.capacitor(g, x + 10, y + 20, 14, 46,
                menu.getEnergyStored(), menu.getMaxEnergyStored(), false);
        GcGui.capacitor(g, x + 150, y + 20, 14, 46,
                menu.getOxygenBuffer(), menu.getOxygenBufferMax(), true);
        GcGui.inventory(g, x, y);
    }
}
