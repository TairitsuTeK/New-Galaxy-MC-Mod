package com.tairitsutek.newgc.Moons.io.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class IoSkyEffects extends DimensionSpecialEffects {

    public IoSkyEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public @NotNull Vec3 getBrightnessDependentFogColor(@NotNull Vec3 fogColor, float brightness) {
        float t = Mth.clamp(brightness, 0f, 1f);
        t = t * t * (3f - 2f * t);

        // 木卫一稀薄的硫化物大气：白天是淡黄灰色雾，夜晚接近黑色。
        float dayR = 0.42f, dayG = 0.37f, dayB = 0.25f;
        float nightR = 0.02f, nightG = 0.02f, nightB = 0.03f;

        return new Vec3(
                nightR + (dayR - nightR) * t,
                nightG + (dayG - nightG) * t,
                nightB + (dayB - nightB) * t
        );
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return true;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTick) {
        // 无大气 → 没有日出/日落色彩
        return null;
    }
}