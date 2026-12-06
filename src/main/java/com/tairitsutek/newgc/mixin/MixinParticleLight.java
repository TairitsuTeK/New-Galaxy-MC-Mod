package com.tairitsutek.newgc.mixin;

import com.tairitsutek.newgc.client.HighAltitudeSky;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 高空飞行时保持星球环境粒子可见。
 *
 * <p>原版 {@link Particle#getLightColor(float)} 在粒子所在位置没有已加载区块时
 * 会返回 0；火箭飞出建筑高度后，金星酸雾、火星沙尘等受光照影响的粒子会变成全黑，
 * 看起来像停止产生。这里在天空开始变黑后改为全亮光照，让这些粒子继续可见。</p>
 *
 * <p>本 Mixin 只写在 {@code newgc.mixins.json} 的 client 列表中，不会在服务端加载。</p>
 */
@Mixin(Particle.class)
public abstract class MixinParticleLight {

    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private void newgc$fullBrightDuringHighAltitudeFlight(
            float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (HighAltitudeSky.shouldUseFullBrightParticles()) {
            cir.setReturnValue(LightTexture.FULL_BRIGHT);
        }
    }
}
