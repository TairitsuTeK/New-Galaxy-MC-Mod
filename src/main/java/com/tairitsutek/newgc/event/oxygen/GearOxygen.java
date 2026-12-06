package com.tairitsutek.newgc.event.oxygen;

import com.tairitsutek.newgc.inventory.GearInventory;
import com.tairitsutek.newgc.item.OxygenTankItem;
import com.tairitsutek.newgc.item.ToolsItem;
import com.tairitsutek.newgc.item.WearablesItem;
import com.tairitsutek.newgc.menu.GearLayout;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 将装备栏内的氧气罐同步为玩家可用的氧气储备。
 * <p>
 * 氧气罐的耐久就是罐内氧气量；消耗和补充都会同时更新物品耐久与
 * {@link OxygenData} 的 TANK 缓存，供右下角 HUD 显示。
 */
public final class GearOxygen {

    private GearOxygen() {
    }

    public static GearInventory gear(Player player) {
        return player.getData(ModAttachments.GEAR.get());
    }

    /** 把装备栏两个氧气罐的容量和余量写入 OxygenData。 */
    public static void sync(Player player, OxygenData data) {
        GearInventory gear = gear(player);
        int capacity = 0;
        int remaining = 0;
        for (int slot = GearLayout.OXYGEN_TANK_1; slot <= GearLayout.OXYGEN_TANK_2; slot++) {
            ItemStack stack = gear.getItem(slot);
            if (stack.getItem() instanceof OxygenTankItem && stack.isDamageableItem()) {
                capacity += stack.getMaxDamage();
                remaining += stack.getMaxDamage() - stack.getDamageValue();
            }
        }
        data.setTankMax(capacity);
        data.setTankOxygen(remaining);
    }

    /** 装备栏氧气罐还能接收的氧气量。 */
    public static int remainingSpace(Player player) {
        GearInventory gear = gear(player);
        int space = 0;
        for (int slot = GearLayout.OXYGEN_TANK_1; slot <= GearLayout.OXYGEN_TANK_2; slot++) {
            ItemStack stack = gear.getItem(slot);
            if (stack.getItem() instanceof OxygenTankItem && stack.isDamageableItem()) {
                space += stack.getDamageValue();
            }
        }
        return space;
    }

    /** 从装备栏氧气罐抽取氧气，返回实际抽取量。 */
    public static int drain(Player player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        GearInventory gear = gear(player);
        int remaining = amount;
        int drained = 0;
        for (int slot = GearLayout.OXYGEN_TANK_1; slot <= GearLayout.OXYGEN_TANK_2 && remaining > 0; slot++) {
            ItemStack stack = gear.getItem(slot);
            if (!(stack.getItem() instanceof OxygenTankItem) || !stack.isDamageableItem()) {
                continue;
            }
            int available = stack.getMaxDamage() - stack.getDamageValue();
            if (available <= 0) {
                continue;
            }
            int take = Math.min(available, remaining);
            stack.setDamageValue(stack.getDamageValue() + take);
            remaining -= take;
            drained += take;
        }
        if (drained > 0) {
            gear.setChanged();
            sync(player, player.getData(ModAttachments.OXYGEN.get()));
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.syncData(ModAttachments.GEAR.get());
            }
        }
        return drained;
    }

    /** 向装备栏氧气罐补充氧气，返回实际补充量。 */
    public static int fill(Player player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        GearInventory gear = gear(player);
        int remaining = amount;
        int filled = 0;
        for (int slot = GearLayout.OXYGEN_TANK_1; slot <= GearLayout.OXYGEN_TANK_2 && remaining > 0; slot++) {
            ItemStack stack = gear.getItem(slot);
            if (!(stack.getItem() instanceof OxygenTankItem) || !stack.isDamageableItem()) {
                continue;
            }
            int damage = stack.getDamageValue();
            if (damage <= 0) {
                continue;
            }
            int give = Math.min(damage, remaining);
            stack.setDamageValue(damage - give);
            remaining -= give;
            filled += give;
        }
        if (filled > 0) {
            gear.setChanged();
            sync(player, player.getData(ModAttachments.OXYGEN.get()));
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.syncData(ModAttachments.GEAR.get());
            }
        }
        return filled;
    }

    /** 面罩或太空服头盔是否已装备。 */
    public static boolean hasOxygenHeadgear(Player player) {
        if (WearablesItem.isOxygenHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) {
            return true;
        }
        GearInventory gear = gear(player);
        return gear.getItem(GearLayout.OXYGEN_MASK).is(WearablesItem.OXYGEN_MASK.get())
                || WearablesItem.isSpacesuitArmor(
                        gear.getItem(GearLayout.SPACESUIT_HEAD), EquipmentSlot.HEAD);
    }

    /** 是否装备了频率模块。 */
    public static boolean hasFrequencyModule(Player player) {
        return gear(player).getItem(GearLayout.FREQUENCY_MODULE)
                .is(ToolsItem.FREQUENCY_MODULE.get());
    }
}
