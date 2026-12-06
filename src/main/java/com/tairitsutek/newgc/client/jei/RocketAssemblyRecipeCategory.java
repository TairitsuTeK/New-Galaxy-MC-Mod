package com.tairitsutek.newgc.client.jei;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.block.MachinesBlock;
import com.tairitsutek.newgc.client.gui.GcGui;
import com.tairitsutek.newgc.menu.RocketAssemblerLayout;
import com.tairitsutek.newgc.recipe.RocketAssemblyRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * JEI 中的 TBMK 工作台配方：按 GUI 外形展示鼻锥、重型合金板、引擎和助推器。
 */
public class RocketAssemblyRecipeCategory implements IRecipeCategory<RocketAssemblyRecipe> {

    public static final RecipeType<RocketAssemblyRecipe> TYPE = RecipeType.create(
            NewGalaxyMain.MODID,
            "rocket_assembly",
            RocketAssemblyRecipe.class
    );

    private final IDrawable icon;

    public RocketAssemblyRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(
                new ItemStack(MachinesBlock.ROCKET_ASSEMBLER_ITEM.get()));
    }

    @Override
    public @NotNull RecipeType<RocketAssemblyRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public @NotNull Component getTitle() {
        return Component.translatable("block.newgc.rocket_assembler");
    }

    @Override
    public int getWidth() {
        return RocketAssemblerLayout.GUI_WIDTH;
    }

    @Override
    public int getHeight() {
        return 146;
    }

    @Override
    public boolean needsRecipeBorder() {
        // 分类自身已经绘制完整的深空面板与描边，不再叠加 JEI 默认边框。
        return false;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RocketAssemblyRecipe recipe,
                          @NotNull IFocusGroup focuses) {
        for (int slot = 0; slot < RocketAssemblerLayout.INPUT_SLOTS; slot++) {
            var ingredient = recipe.getIngredient(slot);
            if (ingredient.isEmpty()) {
                continue;
            }
            builder.addInputSlot(RocketAssemblerLayout.slotX(slot),
                            RocketAssemblerLayout.slotY(slot))
                    .addIngredients(ingredient);
        }
        builder.addOutputSlot(
                        RocketAssemblerLayout.slotX(RocketAssemblerLayout.OUTPUT_SLOT),
                        RocketAssemblerLayout.slotY(RocketAssemblerLayout.OUTPUT_SLOT))
                .addItemStack(recipe.getResult());
    }

    @Override
    public void draw(RocketAssemblyRecipe recipe, @NotNull IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        GcGui.panel(guiGraphics, 0, 0, getWidth(), getHeight());

        // 与 TBMK 工作台一致的火箭轮廓，让 JEI 里也能直观看出部件位置。
        guiGraphics.fill(51, 36, 95, 130, 0x208B8B8B);
        guiGraphics.fill(29, 54, 51, 112, 0x148B8B8B);
        guiGraphics.fill(95, 54, 117, 112, 0x148B8B8B);
        guiGraphics.fill(62, 36, 84, 38, 0x408B8B8B);
        guiGraphics.fill(54, 108, 92, 110, 0x408B8B8B);

        for (int slot = 0; slot < RocketAssemblerLayout.INPUT_SLOTS; slot++) {
            GcGui.slot(guiGraphics,
                    RocketAssemblerLayout.slotX(slot),
                    RocketAssemblerLayout.slotY(slot));
        }
        GcGui.slot(guiGraphics,
                RocketAssemblerLayout.slotX(RocketAssemblerLayout.OUTPUT_SLOT),
                RocketAssemblerLayout.slotY(RocketAssemblerLayout.OUTPUT_SLOT));
    }
}
