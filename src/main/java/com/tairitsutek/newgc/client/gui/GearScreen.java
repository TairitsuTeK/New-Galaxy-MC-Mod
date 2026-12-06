package com.tairitsutek.newgc.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tairitsutek.newgc.client.KeyBindings;
import com.tairitsutek.newgc.item.ToolsItem;
import com.tairitsutek.newgc.item.WearablesItem;
import com.tairitsutek.newgc.menu.GearLayout;
import com.tairitsutek.newgc.menu.GearMenu;
import com.tairitsutek.newgc.network.CloseGearPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

/**
 * 银河装备栏。
 * <p>
 * 左列隔热服、右列太空服；中间一排是面罩、频率模块和两个氧气罐。
 * 不在这里显示氧气数值，氧气 HUD 仍在屏幕右下角。
 */
public class GearScreen extends AbstractContainerScreen<GearMenu> {

    private static final int THERMAL_ACCENT = 0xFFD08A52;
    private static final int OXYGEN_ACCENT = 0xFF78D8F0;
    private static final int SPACESUIT_ACCENT = 0xFFA8E9FF;

    public GearScreen(GearMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("gui.newgc.gear"));
        this.imageWidth = 176;
        this.imageHeight = 166;
    }
    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        GcGui.panel(graphics, x, y, this.imageWidth, this.imageHeight);

        // 三组槽位的组别色条：隔热服、供氧设备、太空服。
        graphics.fill(x + GearLayout.COLUMN_THERMAL_X - 1, y + 4,
                x + GearLayout.COLUMN_THERMAL_X + 17, y + 5, THERMAL_ACCENT);
        graphics.fill(x + GearLayout.MIDDLE_ROW_START_X - 1, y + 4,
                x + GearLayout.MIDDLE_ROW_START_X + 4 * 18 - 1, y + 5, OXYGEN_ACCENT);
        graphics.fill(x + GearLayout.COLUMN_SPACESUIT_X - 1, y + 4,
                x + GearLayout.COLUMN_SPACESUIT_X + 17, y + 5, SPACESUIT_ACCENT);

        for (int i = 0; i < GearMenu.GEAR_SIZE; i++) {
            Slot slot = this.menu.slots.get(i);
            GcGui.slot(graphics, x + slot.x, y + slot.y);
            if (slot.getItem().isEmpty()) {
                if (i == GearLayout.OXYGEN_TANK_1 || i == GearLayout.OXYGEN_TANK_2) {
                    drawO2(graphics, x + slot.x, y + slot.y);
                } else {
                    ItemStack hint = hintFor(i);
                    if (!hint.isEmpty()) {
                        renderGhost(graphics, hint, x + slot.x, y + slot.y);
                    }
                }
            }
        }

        if (this.minecraft != null && this.minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    x + 26, y + 8,
                    x + 75, y + 78,
                    30, 0.0625F, mouseX, mouseY, this.minecraft.player);
        }

        // 玩家背包与快捷栏背景。
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GcGui.slot(graphics, x + 8 + col * 18, y + 84 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            GcGui.slot(graphics, x + 8 + col * 18, y + 142);
        }
    }

    private static ItemStack hintFor(int index) {
        return switch (index) {
            case GearLayout.THERMAL_HEAD -> new ItemStack(WearablesItem.THERMAL_HELMET.get());
            case GearLayout.THERMAL_CHEST -> new ItemStack(WearablesItem.THERMAL_CHESTPLATE.get());
            case GearLayout.THERMAL_LEGS -> new ItemStack(WearablesItem.THERMAL_LEGGINGS.get());
            case GearLayout.THERMAL_FEET -> new ItemStack(WearablesItem.THERMAL_BOOTS.get());

            case GearLayout.OXYGEN_MASK -> new ItemStack(WearablesItem.OXYGEN_MASK.get());
            case GearLayout.FREQUENCY_MODULE -> new ItemStack(ToolsItem.FREQUENCY_MODULE.get());
            case GearLayout.OXYGEN_TANK_1, GearLayout.OXYGEN_TANK_2 -> ItemStack.EMPTY;

            case GearLayout.SPACESUIT_HEAD -> new ItemStack(WearablesItem.HEAVY_DUTY_HELMET.get());
            case GearLayout.SPACESUIT_CHEST -> new ItemStack(WearablesItem.HEAVY_DUTY_CHESTPLATE.get());
            case GearLayout.SPACESUIT_LEGS -> new ItemStack(WearablesItem.HEAVY_DUTY_LEGGINGS.get());
            case GearLayout.SPACESUIT_FEET -> new ItemStack(WearablesItem.HEAVY_DUTY_BOOTS.get());
            default -> ItemStack.EMPTY;
        };
    }

    private static void renderGhost(GuiGraphics graphics, ItemStack stack, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x + 1.5f, y + 1.5f, 0);
        graphics.pose().scale(0.75f, 0.75f, 1.0f);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 0.28f);
        graphics.renderItem(stack, 0, 0);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.pose().popPose();
    }

    private static void drawO2(GuiGraphics graphics, int x, int y) {
        int color = 0xFF3A6C86;
        graphics.drawString(net.minecraft.client.Minecraft.getInstance().font,
                "O", x + 3, y + 3, color, false);
        graphics.drawString(net.minecraft.client.Minecraft.getInstance().font,
                "2", x + 10, y + 7, color, false);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        // 不显示标题、不显示氧气数值；槽位含义通过空槽提示与悬停说明表达。
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE
                || KeyBindings.OPEN_GEAR.matches(keyCode, scanCode)) {
            PacketDistributor.sendToServer(new CloseGearPacket());
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.setScreen(this.minecraft.player.isCreative()
                        ? new CreativeModeInventoryScreen(this.minecraft.player,
                                this.minecraft.player.connection.enabledFeatures(),
                                this.minecraft.player.canUseGameMasterBlocks())
                        : new InventoryScreen(this.minecraft.player));
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.hoveredSlot != null
                && this.hoveredSlot.index < GearMenu.GEAR_SIZE
                && !this.hoveredSlot.hasItem()) {
            Component hint = switch (this.hoveredSlot.index) {
                case GearLayout.THERMAL_HEAD -> Component.translatable("gui.newgc.gear.thermal.helmet");
                case GearLayout.THERMAL_CHEST -> Component.translatable("gui.newgc.gear.thermal.chest");
                case GearLayout.THERMAL_LEGS -> Component.translatable("gui.newgc.gear.thermal.legs");
                case GearLayout.THERMAL_FEET -> Component.translatable("gui.newgc.gear.thermal.feet");
                case GearLayout.OXYGEN_MASK -> Component.translatable("gui.newgc.gear.mask");
                case GearLayout.FREQUENCY_MODULE -> Component.translatable("gui.newgc.gear.frequency");
                case GearLayout.OXYGEN_TANK_1, GearLayout.OXYGEN_TANK_2 ->
                        Component.translatable("gui.newgc.gear.tank");
                case GearLayout.SPACESUIT_HEAD -> Component.translatable("gui.newgc.gear.suit.helmet");
                case GearLayout.SPACESUIT_CHEST -> Component.translatable("gui.newgc.gear.suit.chest");
                case GearLayout.SPACESUIT_LEGS -> Component.translatable("gui.newgc.gear.suit.legs");
                case GearLayout.SPACESUIT_FEET -> Component.translatable("gui.newgc.gear.suit.feet");
                default -> null;
            };
            if (hint != null) {
                graphics.renderTooltip(this.font, hint, mouseX, mouseY);
                return;
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}

