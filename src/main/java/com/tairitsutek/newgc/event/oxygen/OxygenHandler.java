package com.tairitsutek.newgc.event.oxygen;

import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public class OxygenHandler {

    private static final int CONSUME_INTERVAL = 20;   // 1 秒
    private static final int CONSUME_AMOUNT = 3;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        OxygenData data = player.getData(ModAttachments.OXYGEN.get());
        ResourceKey<Level> dim = player.level().dimension();

        // 装备栏氧气罐始终映射到 HUD 的第二根氧气条。
        GearOxygen.sync(player, data);

        // 创造/旁观模式：不消耗，且自动回满
        if (player.isCreative() || player.isSpectator()) {
            if (data.getOxygen() < data.getBaseMax()) {
                data.setOxygen(data.getBaseMax());
            }
            data.setDamageCooldown(0);
            syncIfNeeded(player, data);
            return;
        }

        // 主世界：不消耗，恢复基础氧气（不虚空填充装备栏氧气罐）
        if (dim.equals(Level.OVERWORLD)) {
            if (data.getOxygen() < data.getBaseMax()) {
                data.setOxygen(Math.min(data.getBaseMax(), data.getOxygen() + 10));
            }
            data.setDamageCooldown(0);
            syncIfNeeded(player, data);
            return;
        }

        // 其它维度：必须佩戴供氧头盔/面罩
        if (!GearOxygen.hasOxygenHeadgear(player)) {
            if (player.tickCount % CONSUME_INTERVAL == 0) {
                damageWithoutOxygen(player, data);
            }
            if (player.tickCount % 60 == 0) {
                player.displayClientMessage(
                        Component.translatable("message.newgc.oxygen.no_mask")
                                .withStyle(ChatFormatting.RED), true);
            }
            syncIfNeeded(player, data);
            return;
        }

        if (player.tickCount % CONSUME_INTERVAL == 0) {
            int beforeTank = data.getTankOxygen();
            data.consumeOxygen(CONSUME_AMOUNT);
            int usedTank = beforeTank - data.getTankOxygen();
            if (usedTank > 0) {
                GearOxygen.drain(player, usedTank);
            }
            GearOxygen.sync(player, data);
        }

        // 没氧气 → 掉血
        if (data.isEmpty()) {
            damageWithoutOxygen(player, data);
        } else {
            data.setDamageCooldown(0);
        }

        syncIfNeeded(player, data);
    }

    private static void damageWithoutOxygen(Player player, OxygenData data) {
        data.tickDamageCooldown();
        if (data.getDamageCooldown() > 0) {
            return;
        }
        data.setDamageCooldown(OxygenConfig.DAMAGE_INTERVAL);
        float maxHealth = player.getMaxHealth();
        player.hurt(player.damageSources().generic(), maxHealth * OxygenConfig.DAMAGE_FRACTION);
    }

    private static void syncIfNeeded(Player player, OxygenData data) {
        if (player instanceof ServerPlayer sp && player.tickCount % 5 == 0) {
            PacketDistributor.sendToPlayer(sp,
                    new OxygenSyncPacket(
                            data.getOxygen(),
                            data.getTankOxygen(),
                            data.getTankMax()));
        }
    }
}
