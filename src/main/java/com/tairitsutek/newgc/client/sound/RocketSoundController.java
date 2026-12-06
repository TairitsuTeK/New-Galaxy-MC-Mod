package com.tairitsutek.newgc.client.sound;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.entity.RocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 管理正在点火/上升的火箭音效实例。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class RocketSoundController {

    private static final Map<RocketEntity, RocketIgniteSound> ACTIVE = new WeakHashMap<>();

    private RocketSoundController() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            stopAll();
            return;
        }

        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof RocketEntity rocket)) {
                continue;
            }
            int state = rocket.getState();
            boolean igniting = state == RocketEntity.STATE_COUNTDOWN
                    || state == RocketEntity.STATE_ASCENT;
            RocketIgniteSound sound = ACTIVE.get(rocket);
            if (igniting) {
                if (sound == null || sound.isStopped()) {
                    sound = new RocketIgniteSound(rocket);
                    ACTIVE.put(rocket, sound);
                    Minecraft.getInstance().getSoundManager().play(sound);
                }
            } else if (sound != null) {
                sound.stopSound();
                ACTIVE.remove(rocket);
            }
        }

        ACTIVE.entrySet().removeIf(entry -> {
            RocketEntity rocket = entry.getKey();
            if (!rocket.isAlive() || rocket.level() != level) {
                entry.getValue().stopSound();
                return true;
            }
            return false;
        });
    }

    private static void stopAll() {
        for (RocketIgniteSound sound : ACTIVE.values()) {
            sound.stopSound();
        }
        ACTIVE.clear();
    }
}
