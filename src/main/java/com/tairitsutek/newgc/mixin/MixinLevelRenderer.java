package com.tairitsutek.newgc.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tairitsutek.newgc.client.HighAltitudeSky;
import com.tairitsutek.newgc.client.compat.ShaderCompat;
import com.tairitsutek.newgc.client.render.VanillaSky;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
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
 * <p>本 Mixin 还负责在 Iris/Oculus 光影启用时触发光影的天空程序，详见
 * {@link #newgc$renderShaderSky}。</p>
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

    /**
     * 光影启用时，用原版天空圆盘触发光影的 {@code gbuffers_skybasic}。
     *
     * <p>newgc 的星球维度使用 {@code SkyType.NONE}，原版不会提交任何天空几何体，
     * Iris 因此不会运行光影的天空程序。这里在天空阶段提交一次原版圆盘，
     * 让 Iris 把 {@code GameRenderer#getPositionShader} 替换成 skybasic；
     * 圆盘本身的颜色会被光影的 {@code skyColor} 覆盖，星球颜色由生物群系
     * {@code sky_color} 和维度雾色提供。</p>
     */
    @Inject(
            method = "renderSky",
            at = @At("HEAD"),
            cancellable = true
    )
    private void newgc$renderShaderSky(
            Matrix4f frustumMatrix,
            Matrix4f projectionMatrix,
            float partialTick,
            Camera camera,
            boolean isFoggy,
            Runnable skyFogSetup,
            CallbackInfo ci) {
        if (!ShaderCompat.shouldUseShaderSky()) {
            return;
        }

        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(frustumMatrix);
        RenderSystem.applyModelViewMatrix();
        try {
            skyFogSetup.run();

            Minecraft minecraft = Minecraft.getInstance();
            float red = 1.0F;
            float green = 1.0F;
            float blue = 1.0F;
            if (minecraft.level != null) {
                Vec3 skyColor = minecraft.level.getSkyColor(camera.getPosition(), partialTick);
                red = (float) skyColor.x;
                green = (float) skyColor.y;
                blue = (float) skyColor.z;
            }

            stack.rotateY((float) Math.toRadians(-90.0F));
            RenderSystem.applyModelViewMatrix();
            VanillaSky.render(red, green, blue);
        } finally {
            stack.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }

        ci.cancel();
    }
}
