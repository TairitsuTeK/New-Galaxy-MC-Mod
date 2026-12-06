package com.tairitsutek.newgc.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.event.oxygen.GearOxygen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * 太空环境音：装备栏频率模块启用时播放低音量环境音；未装备时静音
 * 太空中除原版 UI（MASTER）以外的所有世界声音，包括脚步声、方块声、
 * 环境音、唱片和音乐。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class SpaceAmbienceController {

    private static int nextAmbientTick;

    private SpaceAmbienceController() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            nextAmbientTick = 0;
            return;
        }
        if (mc.player.level().dimension().equals(Level.OVERWORLD)
                || !GearOxygen.hasFrequencyModule(mc.player)) {
            nextAmbientTick = 0;
            return;
        }

        ClientLevel level = mc.level;
        if (nextAmbientTick <= 0) {
            nextAmbientTick = 360 + level.random.nextInt(360);
            level.playLocalSound(
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT,
                    0.22F, 0.55F + level.random.nextFloat() * 0.25F,
                    false);
        } else {
            nextAmbientTick--;
        }
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.level.dimension().equals(Level.OVERWORLD)) {
            return;
        }
        SoundSource source = event.getOriginalSound().getSource();
        // MASTER 是原版 forUI 界面音效使用的音源；其余世界声音在真空中全部静音。
        if (source == SoundSource.MASTER) {
            return;
        }
        if (!GearOxygen.hasFrequencyModule(mc.player)) {
            event.setSound(null);
        }
    }
}
