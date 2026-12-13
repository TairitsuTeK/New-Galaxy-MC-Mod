package com.tairitsutek.newgc.Planets.venus.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.client.render.VanillaSky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

/**
 * Venus has a thick, opaque atmosphere: no stars, a hazy yellow sky and a
 * dim, broad sun. The sky is drawn exactly like the vanilla overworld sky
 * (sky disc + FOG_SKY), only with Venus colours.
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class VenusSkyRenderer {

    private static final ResourceLocation SUN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/environment/sun.png");

    private VenusSkyRenderer() {
    }

    @SubscribeEvent
    public static void onRenderSky(RenderLevelStageEvent event) {
        if (com.tairitsutek.newgc.client.compat.ShaderCompat.shouldUseShaderSky()) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(ModDimensions.VENUS_LEVEL_KEY)) return;

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float timeOfDay = mc.level.getTimeOfDay(partialTick);
        float skyBrightness = VanillaSky.brightness(mc.level, partialTick);
        float daylight = skyBrightness * skyBrightness * (3.0F - 2.0F * skyBrightness);
        float skyLight = 0.15F + 0.85F * daylight;

        Matrix4fStack mvStack = RenderSystem.getModelViewStack();
        mvStack.pushMatrix();
        mvStack.mul(event.getModelViewMatrix());
        mvStack.rotateY((float) Math.toRadians(-90.0f));
        RenderSystem.applyModelViewMatrix();

        // 原版天空：金星浓密的硫酸云带来均匀的黄橙色大气，
        // 靠近地平线由雾平滑过渡到更亮的黄白色。
        VanillaSky.render(
                0.78F * skyLight,
                0.64F * skyLight,
                0.30F * skyLight);

        mvStack.pushMatrix();
        mvStack.rotateX((float) Math.toRadians(timeOfDay * 360.0f));
        RenderSystem.applyModelViewMatrix();

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );

        renderSun();

        mvStack.popMatrix();
        mvStack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void renderSun() {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, com.tairitsutek.newgc.client.compat.ShaderCompat.sunTexture(SUN_TEXTURE));
        RenderSystem.setShaderColor(1.0f, 0.82f, 0.42f, 1.0f);

        float size = 18.0f;
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(-size, 95.0f, -size).setUv(0.0f, 0.0f);
        buffer.addVertex(-size, 95.0f, size).setUv(0.0f, 1.0f);
        buffer.addVertex(size, 95.0f, size).setUv(1.0f, 1.0f);
        buffer.addVertex(size, 95.0f, -size).setUv(1.0f, 0.0f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
