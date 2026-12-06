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

package com.tairitsutek.newgc.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tairitsutek.newgc.particle.LaunchSmokeParticleOption;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Galacticraft 风格的火箭尾焰。
 * <p>
 * 倒计时阶段使用小尺寸火焰，上升阶段使用 4 倍尺寸的大火焰；
 * 粒子寿命结束后会生成烟雾，而不是直接消失。
 */
public class LaunchFlameParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float smokeParticleScale;
    private final boolean spawnSmokeShort;

    public LaunchFlameParticle(ClientLevel level, double posX, double posY, double posZ,
                               double motX, double motY, double motZ,
                               boolean launched, SpriteSet sprites) {
        super(level, posX, posY, posZ, 0.0D, 0.0D, 0.0D);
        this.xd = motX;
        this.yd = motY;
        this.zd = motZ;
        this.rCol = 1.0F;
        this.gCol = 120.0F / 255.0F + this.random.nextFloat() / 3.0F;
        this.bCol = 55.0F / 255.0F;
        this.quadSize *= launched ? 4.0F : 0.1F;
        this.smokeParticleScale = this.quadSize;
        this.lifetime = (int) (this.lifetime * 1.0F);
        this.hasPhysics = true;
        this.spawnSmokeShort = launched;
        this.sprites = sprites;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTicks) {
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        float scale = (this.age + partialTicks) / this.lifetime * 32.0F;
        scale = Mth.clamp(scale, 0.0F, 1.0F);
        this.quadSize = this.smokeParticleScale * scale;
        super.render(consumer, camera, partialTicks);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            this.level.addParticle(new LaunchSmokeParticleOption(this.spawnSmokeShort, 1.0F),
                    this.x, this.y + this.random.nextDouble() * 2.0D, this.z,
                    this.xd, this.yd, this.zd);
            this.level.addParticle(new LaunchSmokeParticleOption(this.spawnSmokeShort, 2.5F),
                    this.x, this.y + this.random.nextDouble() * 2.0D, this.z,
                    this.xd, this.yd, this.zd);
            if (!this.spawnSmokeShort) {
                this.level.addParticle(new LaunchSmokeParticleOption(false, 1.0F),
                        this.x, this.y + this.random.nextDouble() * 2.0D, this.z,
                        this.xd, this.yd, this.zd);
                this.level.addParticle(new LaunchSmokeParticleOption(false, 2.5F),
                        this.x, this.y + this.random.nextDouble() * 2.0D, this.z,
                        this.xd, this.yd, this.zd);
            }
            this.remove();
        } else {
            this.setSpriteFromAge(this.sprites);
            this.yd += 0.001D;
            this.move(this.xd, this.yd, this.zd);
            this.gCol += 0.01F;

            if (this.y == this.yo) {
                this.xd *= 1.1D;
                this.zd *= 1.1D;
            }

            this.xd *= 0.96D;
            this.yd *= 0.96D;
            this.zd *= 0.96D;
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public record LaunchedProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new LaunchFlameParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, true, this.sprites);
        }
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new LaunchFlameParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, false, this.sprites);
        }
    }
}
