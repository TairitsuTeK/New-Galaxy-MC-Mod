package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * 原版天空的复刻。
 * <p>
 * 原版天空并不是自定义的渐变穹顶，而是在相机上方 16 格处绘制一张半径 512 的
 * 水平圆盘，颜色由 {@code ColorModulator} 给出；圆盘使用带雾的 position 着色器，
 * 雾距离按水平距离计算（FOG_SKY + CYLINDER），于是天顶是天空色，靠近地平线
 * 平滑过渡到雾色。整个过程由 GPU 逐片元完成，不会出现色带或分层。
 * <p>
 * 因此各星球只需要提供符合现实的大气天空色，就能得到和原版完全一致的天空效果，
 * 并且地平线颜色与地形雾颜色自然一致。
 */
public final class VanillaSky {

    /** 原版天空圆盘高度（相对相机）。 */
    private static final float DISC_HEIGHT = 16.0F;
    /** 原版天空圆盘半径。 */
    private static final float DISC_RADIUS = 512.0F;
    /** 原版圆盘的角度步长。 */
    private static final int DISC_STEP_DEGREES = 45;

    private VanillaSky() {
    }

    /**
     * 原版用于天空颜色的亮度系数：0 = 夜间，1 = 白天。
     * 与 {@code ClientLevel#getSkyColor} 乘到生物群系天空色上的系数一致。
     */
    public static float brightness(Level level, float partialTick) {
        return Mth.clamp(
                Mth.cos(level.getTimeOfDay(partialTick) * (float) (Math.PI * 2)) * 2.0F + 0.5F,
                0.0F, 1.0F);
    }

    /**
     * 绘制原版天空圆盘。
     * <p>
     * 必须在已经乘上相机旋转矩阵、且仍处于 FOG_SKY 雾状态时调用（AFTER_SKY 阶段即可）。
     * 雾色取自当前维度的 {@code getBrightnessDependentFogColor}，所以天空地平线
     * 与地形雾的颜色完全一致。
     *
     * @param r 天顶天空色（已乘昼夜亮度）
     * @param g 天顶天空色（已乘昼夜亮度）
     * @param b 天顶天空色（已乘昼夜亮度）
     */
    public static void render(float r, float g, float b) {
        RenderSystem.setShader(GameRenderer::getPositionShader);
        RenderSystem.setShaderColor(r, g, b, 1.0F);
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.begin(
                VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        buffer.addVertex(0.0F, DISC_HEIGHT, 0.0F);
        for (int i = -180; i <= 180; i += DISC_STEP_DEGREES) {
            float angle = (float) Math.toRadians(i);
            buffer.addVertex(
                    DISC_RADIUS * Mth.cos(angle),
                    DISC_HEIGHT,
                    DISC_RADIUS * Mth.sin(angle));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
    }
}