/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.tairitsutek.newgc.particle;

import com.mojang.serialization.MapCodec;
import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 火箭发射粒子类型。
 * <p>
 * 与 Galacticraft 保持一致：倒计时/上升使用两种不同尺寸的火焰，
 * 火焰寿命结束后转化为烟雾。
 */
public final class ModParticleTypes {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, NewGalaxyMain.MODID);

    /** 倒计时阶段的小火焰。 */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LAUNCH_FLAME =
            PARTICLE_TYPES.register("launch_flame", () -> new SimpleParticleType(false));

    /** 上升阶段的大火焰。 */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LAUNCH_FLAME_LAUNCHED =
            PARTICLE_TYPES.register("launch_flame_launched", () -> new SimpleParticleType(false));

    /** 火焰死亡后生成的烟雾。 */
    public static final DeferredHolder<ParticleType<?>, ParticleType<LaunchSmokeParticleOption>> LAUNCH_SMOKE =
            PARTICLE_TYPES.register("launch_smoke", () -> new ParticleType<>(false) {
                @Override
                public MapCodec<LaunchSmokeParticleOption> codec() {
                    return LaunchSmokeParticleOption.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, LaunchSmokeParticleOption> streamCodec() {
                    return LaunchSmokeParticleOption.STREAM_CODEC;
                }
            });

    private ModParticleTypes() {
    }

    public static void register(IEventBus modEventBus) {
        PARTICLE_TYPES.register(modEventBus);
    }
}
