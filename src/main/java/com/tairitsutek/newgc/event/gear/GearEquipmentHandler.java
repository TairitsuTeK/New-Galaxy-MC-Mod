package com.tairitsutek.newgc.event.gear;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.inventory.GearInventory;
import com.tairitsutek.newgc.item.WearablesItem;
import com.tairitsutek.newgc.menu.GearLayout;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 装备栏右侧太空服槽提供护甲值。
 * <p>
 * 这里只加数值，不把物品移入原版盔甲槽；太空服仍留在银河装备栏中。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public final class GearEquipmentHandler {

    private static final ResourceLocation ARMOR_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "gear_spacesuit_armor");
    private static final ResourceLocation TOUGHNESS_MODIFIER =
            ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "gear_spacesuit_toughness");

    private GearEquipmentHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        GearInventory gear = player.getData(com.tairitsutek.newgc.event.oxygen.ModAttachments.GEAR.get());
        int armor = 0;
        float toughness = 0.0F;
        for (int slot = GearLayout.SPACESUIT_HEAD; slot <= GearLayout.SPACESUIT_FEET; slot++) {
            ItemStack stack = gear.getItem(slot);
            if (!(stack.getItem() instanceof ArmorItem item)
                    || !WearablesItem.isSpacesuitArmor(stack, item.getEquipmentSlot())) {
                continue;
            }
            armor += item.getDefense();
            toughness += item.getToughness();
        }

        apply(player, Attributes.ARMOR, ARMOR_MODIFIER, armor);
        apply(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_MODIFIER, toughness);
    }

    private static void apply(Player player,
                              net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                              ResourceLocation id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (amount > 0.0D) {
            instance.addTransientModifier(new AttributeModifier(
                    id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
