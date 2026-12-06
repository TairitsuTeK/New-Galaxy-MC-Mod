package com.tairitsutek.newgc.inventory;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 12 格银河装备容器。
 * <p>
 * 0-3 隔热服，4 氧气面罩，5 频率模块，6-7 氧气罐，8-11 太空服。
 */
public class GearInventory extends SimpleContainer {

    public static final int SIZE = 12;

    public static final Codec<GearInventory> CODEC =
            ItemStack.OPTIONAL_CODEC.listOf().xmap(GearInventory::fromList, GearInventory::toList);

    public static final StreamCodec<RegistryFriendlyByteBuf, GearInventory> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public GearInventory decode(RegistryFriendlyByteBuf buf) {
                    GearInventory inventory = new GearInventory();
                    for (int i = 0; i < SIZE; i++) {
                        inventory.setItem(i, ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
                    }
                    return inventory;
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, GearInventory inventory) {
                    for (int i = 0; i < SIZE; i++) {
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, inventory.getItem(i));
                    }
                }
            };

    public GearInventory() {
        super(SIZE);
    }

    private static GearInventory fromList(List<ItemStack> stacks) {
        GearInventory inventory = new GearInventory();
        for (int i = 0; i < Math.min(SIZE, stacks.size()); i++) {
            inventory.setItem(i, stacks.get(i));
        }
        return inventory;
    }

    private List<ItemStack> toList() {
        List<ItemStack> stacks = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            stacks.add(this.getItem(i));
        }
        return stacks;
    }
}
