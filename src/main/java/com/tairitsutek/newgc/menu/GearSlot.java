package com.tairitsutek.newgc.menu;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** 银河装备栏槽位：只允许对应类别的装备。 */
public class GearSlot extends Slot {

    private final Predicate<ItemStack> predicate;

    public GearSlot(Container container, int index, int x, int y, Predicate<ItemStack> predicate) {
        super(container, index, x, y);
        this.predicate = predicate;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return stack.isEmpty() || this.predicate.test(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
