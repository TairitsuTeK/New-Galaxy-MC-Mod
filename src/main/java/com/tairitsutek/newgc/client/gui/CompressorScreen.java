package com.tairitsutek.newgc.client.gui;

import com.tairitsutek.newgc.client.jei.JeiRecipeOpener;
import com.tairitsutek.newgc.menu.CompressorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** 压缩机界面：无文字标签，只有输入/输出槽、能量条和进度条。 */
public class CompressorScreen extends StyledContainerScreen<CompressorMenu> {

    public CompressorScreen(CompressorMenu menu, Inventory inv, Component title) {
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
                ? () -> JeiRecipeOpener.open(JeiRecipeOpener.Kind.COMPRESSOR)
                : null;
        return List.of(
                new StatusArea(x + 8, y + 18, 18, 50,
                        () -> SolidFuelGeneratorScreen.energyTooltip(
                                menu.getEnergyStored(), menu.getMaxEnergyStored()), null),
                new StatusArea(x + 80, y + 32, 28, 20,
                        CompressorScreen::recipeTooltip,
                        openRecipes)
        );
    }

    static List<Component> recipeTooltip() {
        return List.of(JeiRecipeOpener.recipeHint());
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        GcGui.panel(g, x, y, imageWidth, imageHeight);
        GcGui.slot(g, x + 56, y + 34);
        GcGui.slot(g, x + 116, y + 34);
        GcGui.capacitor(g, x + 10, y + 20, 14, 46,
                menu.getEnergyStored(), menu.getMaxEnergyStored(), false);
        GcGui.arrow(g, x + 82, y + 34,
                menu.getProgress(), menu.getMaxProgress());
        GcGui.inventory(g, x, y);
    }
}
