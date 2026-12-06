package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;

/**
 * 连续渐变的大气穹顶。
 * <p>
 * 与早期按“纬度带纯色四边形”绘制的大气不同，这里把颜色写到每个顶点上，
 * 由 GPU 在顶点之间做线性插值，因此不会出现一条条可见的色带。
 * 可用于木卫一、土星、土卫六等需要平滑地平线过渡的天空。
 * <p>
 * 单位球顶点与每个顶点所属的纬度行只在类加载时计算一次，渲染时只做
 * 颜色插值和顶点提交，避免每帧重复进行数万次三角函数运算。
 */
public final class SmoothSkyAtmosphere {

    /** 纬度细分。相邻顶点约 2.8°，配合逐顶点颜色足以消除可见分层。 */
    private static final int LAT_BANDS = 64;
    private static final int LON_BANDS = 128;
    private static final int VERTEX_COUNT = LAT_BANDS * LON_BANDS * 4;

    private static final float[] UNIT_X = new float[VERTEX_COUNT];
    private static final float[] UNIT_Y = new float[VERTEX_COUNT];
    private static final float[] UNIT_Z = new float[VERTEX_COUNT];
    /** 每个顶点所属的纬度行，用于索引该行的渐变系数。 */
    private static final int[] LAT_ROW = new int[VERTEX_COUNT];
    /** 每个纬度行的渐变系数，每次绘制前按地平线集中程度重算。 */
    private static final float[] BLEND_BY_ROW = new float[LAT_BANDS + 1];

    static {
        int vertex = 0;
        for (int lat = 0; lat < LAT_BANDS; lat++) {
            float lat0 = (float) Math.toRadians(-90.0F + 180.0F * lat / LAT_BANDS);
            float lat1 = (float) Math.toRadians(-90.0F + 180.0F * (lat + 1) / LAT_BANDS);
            for (int lon = 0; lon < LON_BANDS; lon++) {
                float lon0 = (float) Math.toRadians(360.0F * lon / LON_BANDS);
                float lon1 = (float) Math.toRadians(360.0F * (lon + 1) / LON_BANDS);
                vertex = cacheVertex(vertex, lat0, lon0, lat);
                vertex = cacheVertex(vertex, lat0, lon1, lat);
                vertex = cacheVertex(vertex, lat1, lon1, lat + 1);
                vertex = cacheVertex(vertex, lat1, lon0, lat + 1);
            }
        }
    }

    private SmoothSkyAtmosphere() {
    }

    private static int cacheVertex(int index, float lat, float lon, int latRow) {
        UNIT_X[index] = (float) Math.cos(lat) * (float) Math.cos(lon);
        UNIT_Y[index] = (float) Math.sin(lat);
        UNIT_Z[index] = (float) Math.cos(lat) * (float) Math.sin(lon);
        LAT_ROW[index] = latRow;
        return index + 1;
    }

    /**
     * 在当前位置绘制一个以相机为中心的大气球。
     *
     * @param radius            球半径（通常 100）
     * @param alpha             整体透明度
     * @param horizonR/G/B      地平线颜色
     * @param zenithR/G/B       天顶颜色
     * @param horizonSharpness  地平线集中程度，越大越集中在低空
     */
    public static void render(float radius, float alpha,
                              float horizonR, float horizonG, float horizonB,
                              float zenithR, float zenithG, float zenithB,
                              float horizonSharpness) {
        // 默认天顶保留 25% 不透明度：稀薄大气在天顶接近透明，
        // 背后星空可以透出来，适合木卫一、土星、土卫二这类薄大气。
        render(radius, alpha,
                horizonR, horizonG, horizonB,
                zenithR, zenithG, zenithB,
                horizonSharpness, 0.25F);
    }

    /**
     * 带“天顶不透明度”控制的版本，用于土卫六这类整层都很浓密的大气。
     *
     * @param zenithAlphaScale 天顶处保留的不透明度比例（0 = 完全透明，1 = 与地平线一样浓）
     */
    public static void render(float radius, float alpha,
                              float horizonR, float horizonG, float horizonB,
                              float zenithR, float zenithG, float zenithB,
                              float horizonSharpness, float zenithAlphaScale) {
        if (alpha <= 0.001F) {
            return;
        }

        // 0 = 天顶，1 = 地平线。只在纬度行上计算一次，四边形内部由 GPU 平滑插值。
        float sharpness = Math.max(0.05F, horizonSharpness);
        for (int row = 0; row <= LAT_BANDS; row++) {
            float lat = (float) Math.toRadians(-90.0F + 180.0F * row / LAT_BANDS);
            float horizon = Mth.clamp(1.0F - Math.abs(Mth.sin(lat)), 0.0F, 1.0F);
            BLEND_BY_ROW[row] = (float) Math.pow(horizon, sharpness);
        }
        float floor = Mth.clamp(zenithAlphaScale, 0.0F, 1.0F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int i = 0; i < VERTEX_COUNT; i++) {
            float blend = BLEND_BY_ROW[LAT_ROW[i]];
            float r = Mth.lerp(blend, zenithR, horizonR);
            float g = Mth.lerp(blend, zenithG, horizonG);
            float b = Mth.lerp(blend, zenithB, horizonB);
            float a = alpha * (floor + (1.0F - floor) * blend);
            buffer.addVertex(UNIT_X[i] * radius, UNIT_Y[i] * radius, UNIT_Z[i] * radius)
                    .setColor(r, g, b, a);
        }

        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }
}
