package com.tairitsutek.newgc.Moons.titan.client;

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
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.List;

@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class TitanSky {

    public static final ResourceLocation EFFECT =
            ResourceLocation.fromNamespaceAndPath("newgc", "titan_sky");

    private static final double ORBITAL_AU = 9.537;
    private static final float SKY_DISTANCE = 100.0f;
    private static final float ATMOSPHERE_FADE_START = 160.0f;
    private static final float ATMOSPHERE_FADE_END = 480.0f;
    private static final ResourceLocation SUN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/environment/sun.png");

    private record Nearby(ResourceLocation texture, double radius, double separation) {
    }

    private static final List<Nearby> NEARBY = List.of(
            new Nearby(icon("saturn"), 9.45000, 0.008170)
    );

    private TitanSky() {
    }

    private static ResourceLocation icon(String id) {
        return ResourceLocation.fromNamespaceAndPath("newgc", "textures/gui/" + id + "_icon.png");
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(EFFECT, new Effects());
    }

    @SubscribeEvent
    public static void onRenderSky(RenderLevelStageEvent event) {
        if (com.tairitsutek.newgc.client.compat.ShaderCompat.shouldUseShaderSky()) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(ModDimensions.TITAN_LEVEL_KEY)) {
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float timeOfDay = mc.level.getTimeOfDay(partialTick);
        // 只在太阳/土星亮度上使用的高度淡出。
        float spaceFade = spaceFade(mc);
        // 原版天空亮度：夜晚天空会变暗，但浓密大气不会变成纯黑，
        // 因此保留 15% 的夜间底色，与地平线的夜间雾色自然衔接。
        float skyBrightness = VanillaSky.brightness(mc.level, partialTick);
        float daylight = skyBrightness * skyBrightness * (3.0F - 2.0F * skyBrightness);
        float skyLight = 0.15F + 0.85F * daylight;

        Matrix4fStack mvStack = RenderSystem.getModelViewStack();
        mvStack.pushMatrix();
        mvStack.mul(event.getModelViewMatrix());
        mvStack.rotateY((float) Math.toRadians(-90.0f));
        RenderSystem.applyModelViewMatrix();

        // 原版天空：天顶是土卫六浓密的橙色霾，靠近地平线由雾平滑过渡到雾色。
        // 逐片元雾计算，没有纬度带，也不会出现任何分层。
        VanillaSky.render(
                0.74F * skyLight,
                0.52F * skyLight,
                0.28F * skyLight);

        mvStack.pushMatrix();
        mvStack.rotateX((float) Math.toRadians(timeOfDay * 360.0f));
        RenderSystem.applyModelViewMatrix();

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();

        // 太阳和土星在浓雾中很暗，离开大气层后才恢复亮度。
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        renderSun(0.18f + 0.82f * spaceFade);
        for (int i = 0; i < NEARBY.size(); i++) {
            renderBody(NEARBY.get(i), i, spaceFade);
        }

        mvStack.popMatrix();
        mvStack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /**
     * 0 = 大气层内，1 = 已离开大气层。
     * 用于太阳/土星在浓密大气中的亮度淡入，并衔接
     * {@link com.tairitsutek.newgc.client.HighAltitudeSky} 的高空星空。
     */
    private static float spaceFade(Minecraft mc) {
        if (mc.player == null) {
            return 0.0f;
        }
        float t = (float) Mth.clamp(
                (mc.player.getY() - ATMOSPHERE_FADE_START)
                        / (ATMOSPHERE_FADE_END - ATMOSPHERE_FADE_START),
                0.0, 1.0);
        return t * t * (3.0f - 2.0f * t);
    }

    private static void renderSun(float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        double angularDegrees = Mth.clamp(
                0.53 * 8.0 / Math.max(0.15, ORBITAL_AU), 0.10, 12.0);
        float size = sizeFromAngular(angularDegrees);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, com.tairitsutek.newgc.client.compat.ShaderCompat.sunTexture(SUN_TEXTURE));
        RenderSystem.setShaderColor(1.0f, 0.82f, 0.58f, alpha);

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        addQuad(buffer, size, 180.0f, 65.0f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void renderBody(Nearby body, int index, float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        double angularDegrees = Math.toDegrees(
                2.0 * Math.atan(body.radius() * 0.002 / Math.max(0.0001, body.separation())));
        float size = sizeFromAngular(Mth.clamp(angularDegrees, 0.2, 40.0));
        size = Mth.clamp(size, 0.6f, 18.0f);

        int hash = body.texture().hashCode();
        float azimuth = Math.floorMod(hash, 360);
        float altitude = 18.0f + Math.floorMod(hash / 360, 48);
        if (index % 2 == 1) azimuth = (azimuth + 180.0f) % 360.0f;

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, body.texture());
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        addQuad(buffer, size, azimuth, altitude);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static float sizeFromAngular(double angularDegrees) {
        double radius = Math.toRadians(angularDegrees) * 0.5;
        return (float) (SKY_DISTANCE * Math.tan(radius));
    }

    private static void addQuad(BufferBuilder buffer, float size,
                                float azimuthDeg, float altitudeDeg) {
        float az = (float) Math.toRadians(azimuthDeg);
        float alt = (float) Math.toRadians(altitudeDeg);
        float cosAlt = (float) Math.cos(alt);
        Vector3f center = new Vector3f(
                SKY_DISTANCE * (float) Math.sin(az) * cosAlt,
                SKY_DISTANCE * (float) Math.sin(alt),
                SKY_DISTANCE * (float) Math.cos(az) * cosAlt
        );

        Vector3f dir = new Vector3f(center).normalize();
        Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f);
        if (Math.abs(dir.y) > 0.99f) up.set(0.0f, 0.0f, 1.0f);
        Vector3f right = new Vector3f(dir).cross(up).normalize().mul(size);
        Vector3f localUp = new Vector3f(dir).cross(right).normalize().mul(size);

        Vector3f tl = new Vector3f(center).sub(right).add(localUp);
        Vector3f bl = new Vector3f(center).sub(right).sub(localUp);
        Vector3f br = new Vector3f(center).add(right).sub(localUp);
        Vector3f tr = new Vector3f(center).add(right).add(localUp);

        buffer.addVertex(tl.x, tl.y, tl.z).setUv(0.0f, 0.0f);
        buffer.addVertex(bl.x, bl.y, bl.z).setUv(0.0f, 1.0f);
        buffer.addVertex(br.x, br.y, br.z).setUv(1.0f, 1.0f);
        buffer.addVertex(tr.x, tr.y, tr.z).setUv(1.0f, 0.0f);
    }

    private static final class Effects extends DimensionSpecialEffects {
        private Effects() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTick) {
            return null;
        }

        @Override
        public @NotNull Vec3 getBrightnessDependentFogColor(@NotNull Vec3 fogColor, float brightness) {
            // 白天为橙褐色雾，夜间变为更暗的棕黑色。
            float dayR = 0.82f, dayG = 0.60f, dayB = 0.37f;
            float nightR = 0.08f, nightG = 0.06f, nightB = 0.045f;

            float t = Mth.clamp(brightness, 0.0f, 1.0f);
            t = t * t * (3.0f - 2.0f * t);

            return new Vec3(
                    nightR + (dayR - nightR) * t,
                    nightG + (dayG - nightG) * t,
                    nightB + (dayB - nightB) * t);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            // 土卫六拥有比地球更浓的氮气/甲烷大气。
            return true;
        }
    }

}
