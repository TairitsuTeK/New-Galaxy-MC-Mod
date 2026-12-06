package com.tairitsutek.newgc.client.sound;

import com.tairitsutek.newgc.entity.RocketEntity;
import com.tairitsutek.newgc.sound.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Galacticraft 同款火箭点火循环音。
 * 倒计时期间音调从低到高，起飞后保持全音调。
 */
public class RocketIgniteSound extends AbstractTickableSoundInstance {

    private final RocketEntity rocket;

    public RocketIgniteSound(RocketEntity rocket) {
        super(ModSounds.ROCKET_IGNITE.get(), SoundSource.NEUTRAL, rocket.level().getRandom());
        this.rocket = rocket;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.0001F;
        this.pitch = 0.55F;
        this.looping = true;
        this.delay = 0;
        this.setSoundLocation(rocket.getX(), rocket.getY(), rocket.getZ());
    }

    @Override
    public void tick() {
        if (!this.rocket.isAlive()) {
            this.stop();
            return;
        }

        int state = this.rocket.getState();
        if (state == RocketEntity.STATE_COUNTDOWN) {
            float progress = 1.0F - this.rocket.getTimer()
                    / (float) RocketEntity.COUNTDOWN_TICKS;
            this.pitch = 0.55F + 0.45F * progress;
            this.volume = 0.85F;
        } else if (state == RocketEntity.STATE_ASCENT) {
            this.pitch = 1.0F;
            this.volume = 1.0F;
        } else {
            this.stop();
            return;
        }

        this.setSoundLocation(this.rocket.getX(), this.rocket.getY(), this.rocket.getZ());
    }

    private void setSoundLocation(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void stopSound() {
        this.stop();
    }
}
