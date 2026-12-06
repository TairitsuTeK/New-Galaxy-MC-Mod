package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.menu.SolidFuelGeneratorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 固体燃料发电机界面：只保留可视化能量条和燃烧条。 */
public class SolidFuelGeneratorScreen extends StyledContainerScreen<SolidFuelGeneratorMenu> {

    public SolidFuelGeneratorScreen(SolidFuelGeneratorMenu menu, Inventory inv, Component title) {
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
                        () -> energyTooltip(menu.getEnergyStored(), menu.getMaxEnergyStored()),
                        null),
                new StatusArea(x + 74, y + 52, 28, 20,
                        () -> List.of(
                                Component.translatable("gui.newgc.machine.burn")
                                        .withStyle(ChatFormatting.GOLD),
                                Component.translatable("gui.newgc.machine.tick_value",
                                        menu.getBurnTime(), menu.getMaxBurnTime())),
                        null)
        );
    }

    static List<Component> energyTooltip(int stored, int max) {
        int percent = max <= 0 ? 0 : Math.round(stored * 100.0F / max);
        return List.of(
                Component.translatable("gui.newgc.machine.energy")
                        .withStyle(ChatFormatting.GOLD),
                Component.translatable("gui.newgc.machine.energy_value", stored, max),
                Component.translatable("gui.newgc.machine.percent", percent));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        GcGui.slot(g, x + 80, y + 35);
        GcGui.capacitor(g, x + 10, y + 20, 14, 46,
                menu.getEnergyStored(), menu.getMaxEnergyStored(), false);
        GcGui.arrow(g, x + 76, y + 54,
                menu.getBurnTime(), menu.getMaxBurnTime());
        GcGui.inventory(g, x, y);
    }
}
