package com.tairitsutek.newgc.menu;

import com.tairitsutek.newgc.block.entity.SolidFuelGeneratorBlockEntity;
import com.tairitsutek.newgc.entity.RocketEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * 火箭储物舱：9 格货物 + 1 格燃料箱 + 玩家背包。
 * <p>
 * 发射时拆下的 3x3 发射平台会被自动放进货物区；燃料箱用于显示火箭燃料，
 * 当前创造模式下燃料不会消耗，燃料物品也不会被消耗。
 */
public class RocketStorageMenu extends AbstractContainerMenu {

    /** 燃料槽在 slots 列表中的索引。 */
    public static final int FUEL_SLOT = RocketEntity.CARGO_SIZE;
    /** 玩家背包第一个槽位的索引。 */
    public static final int PLAYER_SLOT_START = FUEL_SLOT + 1;

    private final Container cargo;
    private final Container fuelTank;
    private final ContainerData fuelData;

    public RocketStorageMenu(int id, Inventory playerInv, Container cargo,
                             Container fuelTank, ContainerData fuelData) {
        super(ModMenus.ROCKET_STORAGE.get(), id);
        checkContainerSize(cargo, RocketEntity.CARGO_SIZE);
        checkContainerSize(fuelTank, 1);
        this.cargo = cargo;
        this.fuelTank = fuelTank;
        this.fuelData = fuelData;
        cargo.startOpen(playerInv.player);
        fuelTank.startOpen(playerInv.player);

        for (int col = 0; col < RocketEntity.CARGO_SIZE; col++) {
            addSlot(new Slot(cargo, col, 8 + col * 18, 20));
        }

        // 火箭燃料箱：只接受可燃物；创造模式下放入的物品不会被消耗。
        addSlot(new Slot(fuelTank, 0, 8, 44) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return SolidFuelGeneratorBlockEntity.getBurnTime(stack) > 0;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }

        addDataSlots(fuelData);
    }

    public RocketStorageMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
        this(id, playerInv,
                new SimpleContainer(RocketEntity.CARGO_SIZE),
                new SimpleContainer(1),
                new SimpleContainerData(2));
    }

    /** 当前燃料量（创造模式下始终为满）。 */
    public int getFuel() {
        return this.fuelData.get(0);
    }

    /** 燃料箱容量。 */
    public int getFuelCapacity() {
        return Math.max(1, this.fuelData.get(1));
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < PLAYER_SLOT_START) {
            // 货物/燃料槽 -> 玩家背包
            if (!this.moveItemStackTo(stack, PLAYER_SLOT_START, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // 玩家背包 -> 优先燃料槽（可燃料物品），其次货物区
            boolean moved = SolidFuelGeneratorBlockEntity.getBurnTime(stack) > 0
                    && this.moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false);
            if (!moved && !this.moveItemStackTo(stack, 0, RocketEntity.CARGO_SIZE, false)) {
                return ItemStack.EMPTY;
            }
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
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.cargo.stopOpen(player);
        this.fuelTank.stopOpen(player);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }
}

