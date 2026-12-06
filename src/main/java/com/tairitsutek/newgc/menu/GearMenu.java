package com.tairitsutek.newgc.menu;

import com.tairitsutek.newgc.event.oxygen.ModAttachments;
import com.tairitsutek.newgc.inventory.GearInventory;
import com.tairitsutek.newgc.item.OxygenTankItem;
import com.tairitsutek.newgc.item.ToolsItem;
import com.tairitsutek.newgc.item.WearablesItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 12 格银河装备栏 + 玩家背包。
 * <p>
 * 左列隔热服，右列太空服，中间一排为面罩、频率模块和两个氧气罐。
 */
public class GearMenu extends AbstractContainerMenu {

    public static final int GEAR_SIZE = GearInventory.SIZE;
    private final SimpleContainer gear;
    private @Nullable ContainerListener gearListener;

    public GearMenu(int id, Inventory playerInventory) {
        super(ModMenus.GEAR.get(), id);
        Player player = playerInventory.player;
        this.gear = player.level().isClientSide()
                ? new SimpleContainer(GEAR_SIZE)
                : player.getData(ModAttachments.GEAR.get());

        for (int i = 0; i < GEAR_SIZE; i++) {
            this.addSlot(new GearSlot(this.gear, i,
                    GearLayout.slotX(i), GearLayout.slotY(i), predicateFor(i)));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + (row + 1) * 9,
                        8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        if (player instanceof ServerPlayer serverPlayer) {
            this.gearListener = container -> serverPlayer.syncData(ModAttachments.GEAR.get());
            this.gear.addListener(this.gearListener);
            serverPlayer.syncData(ModAttachments.GEAR.get());
        }
    }

    private static java.util.function.Predicate<ItemStack> predicateFor(int index) {
        return switch (index) {
            case GearLayout.THERMAL_HEAD ->
                    stack -> WearablesItem.isThermalArmor(stack, EquipmentSlot.HEAD);
            case GearLayout.THERMAL_CHEST ->
                    stack -> WearablesItem.isThermalArmor(stack, EquipmentSlot.CHEST);
            case GearLayout.THERMAL_LEGS ->
                    stack -> WearablesItem.isThermalArmor(stack, EquipmentSlot.LEGS);
            case GearLayout.THERMAL_FEET ->
                    stack -> WearablesItem.isThermalArmor(stack, EquipmentSlot.FEET);

            case GearLayout.OXYGEN_MASK ->
                    stack -> stack.is(WearablesItem.OXYGEN_MASK.get());
            case GearLayout.FREQUENCY_MODULE ->
                    stack -> stack.is(ToolsItem.FREQUENCY_MODULE.get());
            case GearLayout.OXYGEN_TANK_1, GearLayout.OXYGEN_TANK_2 ->
                    stack -> stack.getItem() instanceof OxygenTankItem;

            case GearLayout.SPACESUIT_HEAD ->
                    stack -> WearablesItem.isSpacesuitArmor(stack, EquipmentSlot.HEAD);
            case GearLayout.SPACESUIT_CHEST ->
                    stack -> WearablesItem.isSpacesuitArmor(stack, EquipmentSlot.CHEST);
            case GearLayout.SPACESUIT_LEGS ->
                    stack -> WearablesItem.isSpacesuitArmor(stack, EquipmentSlot.LEGS);
            case GearLayout.SPACESUIT_FEET ->
                    stack -> WearablesItem.isSpacesuitArmor(stack, EquipmentSlot.FEET);
            default -> stack -> false;
        };
    }

    public Container getGear() {
        return this.gear;
    }

    @Override
    public void removed(@NotNull Player player) {
        if (this.gearListener != null) {
            this.gear.removeListener(this.gearListener);
            this.gearListener = null;
        }
        super.removed(player);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();

        if (index < GEAR_SIZE) {
            if (!this.moveItemStackTo(stack, GEAR_SIZE, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, GEAR_SIZE, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }
}
