package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.client.jei.JeiRecipeOpener;
import com.tairitsutek.newgc.menu.AlloySmelterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 合金熔炉界面：双输入槽无标签，避免文字与槽位重叠。 */
public class AlloySmelterScreen extends StyledContainerScreen<AlloySmelterMenu> {

    public AlloySmelterScreen(AlloySmelterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected List<StatusArea> statusAreas() {
        int x = this.leftPos;
        int y = this.topPos;
        Runnable openRecipes = JeiRecipeOpener.isAvailable()
                ? () -> JeiRecipeOpener.open(JeiRecipeOpener.Kind.ALLOY_SMELTING)
                : null;
        return List.of(
                new StatusArea(x + 8, y + 18, 18, 50,
                        () -> SolidFuelGeneratorScreen.energyTooltip(
                                menu.getEnergyStored(), menu.getMaxEnergyStored()), null),
                new StatusArea(x + 76, y + 32, 28, 20,
                        CompressorScreen::recipeTooltip,
                        openRecipes)
        );
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        GcGui.slot(g, x + 47, y + 24);
        GcGui.slot(g, x + 47, y + 48);
        GcGui.slot(g, x + 116, y + 34);
        GcGui.capacitor(g, x + 10, y + 20, 14, 46,
                menu.getEnergyStored(), menu.getMaxEnergyStored(), false);
        GcGui.arrow(g, x + 78, y + 34,
                menu.getProgress(), menu.getMaxProgress());
        GcGui.inventory(g, x, y);
    }
}
