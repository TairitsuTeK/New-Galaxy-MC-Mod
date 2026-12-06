package com.tairitsutek.newgc.mixin;

import com.tairitsutek.newgc.client.HighAltitudeSky;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 高空上升时隐藏原版云层。
 *
 * <p>原版云层在 {@code RenderLevelStageEvent.Stage.AFTER_SKY} 之后才绘制，
 * 会覆盖黑色太空天空，形成悬在太空中的方块状云。这里在云层渲染入口直接取消，
 * 让 {@link HighAltitudeSky} 接管整个天空。</p>
 *
 * <p>本 Mixin 只写在 {@code newgc.mixins.json} 的 client 列表中，不会在服务端加载。</p>
 */
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void newgc$hideCloudsDuringHighAltitudeFlight(CallbackInfo ci) {
        if (HighAltitudeSky.shouldHideVanillaClouds()) {
            ci.cancel();
        }
    }
}
