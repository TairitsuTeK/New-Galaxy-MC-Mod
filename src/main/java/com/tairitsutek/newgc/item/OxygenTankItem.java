package com.tairitsutek.newgc.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 氧气罐。右键不再直接充氧，放入银河装备栏的氧气罐槽位后自动供应氧气。
 */
public class OxygenTankItem extends Item {

    public OxygenTankItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @NotNull TooltipContext context,
                                List<Component> tooltip, @NotNull TooltipFlag flag) {
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip.newgc.oxygen_tank.remaining",
                        remaining, stack.getMaxDamage())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.newgc.oxygen_tank.equip")
                .withStyle(ChatFormatting.GRAY));
    }
}
