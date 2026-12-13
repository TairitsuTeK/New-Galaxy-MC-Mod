package com.tairitsutek.newgc.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.entity.RocketDestinations;
import com.tairitsutek.newgc.entity.RocketEntity;
import com.tairitsutek.newgc.entity.RocketFlightProfile;
import com.tairitsutek.newgc.gui.StarMapAssets;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "newgc",
   value = {Dist.CLIENT}
)
public final class HighAltitudeSky {
   private static final double ATMOSPHERE_START = 160.0;
   private static final double ATMOSPHERE_FULL = 480.0;
   private static final float STAR_DISTANCE = 55.0F;
   private static final float BODY_DISTANCE = 50.0F;
   private static final float SUN_DISTANCE = 100.0F;
   private static final float SUN_SIZE = 30.0F;
   private static final ResourceLocation SUN_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/environment/sun.png");
   private static final int STAR_COUNT = 1800;
   private static final float[] BODY_AZIMUTHS = new float[]{210.0F, 150.0F, 250.0F, 30.0F, 330.0F};
   private static final float[] BODY_ALTITUDES = new float[]{24.0F, 15.0F, 12.0F, 30.0F, 18.0F};
   private static final float BODY_BASE_SIZE = 0.45F;
   private static final float MIN_BODY_SIZE = 0.12F;
   private static final Map<String, Float> BODY_RADIUS_RATIOS = Map.ofEntries(
      Map.entry("mercury", 0.383F),
      Map.entry("venus", 0.949F),
      Map.entry("earth", 1.0F),
      Map.entry("mars", 0.532F),
      Map.entry("ceres", 0.074F),
      Map.entry("jupiter", 11.21F),
      Map.entry("saturn", 9.45F),
      Map.entry("uranus", 4.01F),
      Map.entry("neptune", 3.88F),
      Map.entry("pluto", 0.187F),
      Map.entry("makemake", 0.1F),
      Map.entry("haumea", 0.12F),
      Map.entry("eris", 0.18F),
      Map.entry("proxima_b", 1.1F),
      Map.entry("moon", 0.273F),
      Map.entry("phobos", 0.0018F),
      Map.entry("deimos", 0.001F),
      Map.entry("io", 0.286F),
      Map.entry("europa", 0.245F),
      Map.entry("ganymede", 0.413F),
      Map.entry("callisto", 0.378F),
      Map.entry("titan", 0.404F),
      Map.entry("enceladus", 0.04F),
      Map.entry("titania", 0.124F),
      Map.entry("oberon", 0.117F),
      Map.entry("triton", 0.212F),
      Map.entry("charon", 0.095F),
      Map.entry("hiiaka", 0.03F)
   );
   private static final float CURRENT_PLANET_BASE_SIZE = 92.0F;
   private static final float CURRENT_PLANET_MIN_SCALE = 0.18F;
   private static final float CURRENT_PLANET_DISTANCE = 60.0F;
   /** 本星球贴图开始显示的 fade 阈值，也是星球环境粒子的停止阈值。 */
   private static final float CURRENT_PLANET_FADE_START = 0.35F;

   private HighAltitudeSky() {
   }

   @SubscribeEvent
   public static void onComputeFogColor(ComputeFogColor event) {
      float fade = altitudeFade();
      if (!(fade <= 0.0F)) {
         float keep = 1.0F - fade;
         event.setRed(event.getRed() * keep);
         event.setGreen(event.getGreen() * keep);
         event.setBlue(event.getBlue() * keep);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRenderSky(RenderLevelStageEvent event) {
      if (com.tairitsutek.newgc.client.compat.ShaderCompat.shouldUseShaderSky()) return;
      if (event.getStage() == Stage.AFTER_SKY) {
         float fade = altitudeFade();
         if (!(fade <= 0.005F)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               renderDome(fade);
               Matrix4fStack stack = RenderSystem.getModelViewStack();
               stack.pushMatrix();
               stack.mul(event.getModelViewMatrix());
               RenderSystem.applyModelViewMatrix();
               renderStars(fade);
               renderCurrentPlanetBelow(mc, fade);
               float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
               renderSun(mc.level.getTimeOfDay(partialTick), fade);
               renderNearbyBodies(mc, fade);
               stack.popMatrix();
               RenderSystem.applyModelViewMatrix();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               RenderSystem.enableCull();
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.disableBlend();
               RenderSystem.defaultBlendFunc();
            }
         }
      }
   }

   private static float altitudeFade() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         if (mc.level.dimension().equals(ModDimensions.SPACE_LEVEL_KEY)) {
            return 0.0F;
         } else {
            if (mc.player.getVehicle() instanceof RocketEntity rocket && (rocket.getState() == 2 || rocket.getState() == 4)) {
               double climbed = rocket.getY() - rocket.getStartY();
               float t = (float)Mth.clamp((climbed - 160.0) / 320.0, 0.0, 1.0);
               return t * t * (3.0F - 2.0F * t);
            }

            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   private static void renderDome(float fade) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.depthMask(false);
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
      Matrix4fStack stack = RenderSystem.getModelViewStack();
      stack.pushMatrix();
      stack.identity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-1.0F, 1.0F, -1.0F, 1.0F, -1.0F, 1.0F), VertexSorting.ORTHOGRAPHIC_Z);
      int alpha = Mth.clamp((int)(fade * 255.0F), 0, 255);
      Tesselator tesselator = Tesselator.getInstance();
      BufferBuilder buffer = tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      addColoredQuad(buffer, alpha, -1.0F, -1.0F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, -1.0F, 0.0F);
      BufferUploader.drawWithShader(buffer.buildOrThrow());
      stack.popMatrix();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.setProjectionMatrix(oldProjection, VertexSorting.DISTANCE_TO_ORIGIN);
   }

   public static boolean shouldHideVanillaClouds() {
      return altitudeFade() > 0.0F;
   }

   /**
    * 高空飞行时让尘埃、烟雾等受光照影响的粒子使用全亮光照。
    *
    * <p>{@code Particle#getLightColor} 在玩家离开已加载区块或建筑高度后
    * 会返回 0，导致金星酸雾、火星沙尘等粒子全黑而看起来像停止产生；火箭火焰等
    * 自发光粒子不受影响。这里只在天空开始变黑后启用全亮，不影响地面上的正常粒子。</p>
    */
   public static boolean shouldUseFullBrightParticles() {
      return altitudeFade() > 0.0F;
   }

   /**
    * 脚下开始显示本星球贴图后，停止继续生成星球环境粒子。
    *
    * <p>天空刚开始变黑时粒子仍保留；当 {@link #renderCurrentPlanetBelow} 开始显示
    * 本星球贴图（fade ≥ 0.35）时，说明已经离开大气层，金星酸雾、火星沙尘、
    * 木星风暴粒子等不应再继续围绕火箭生成。火箭自身尾焰/烟雾不经过这里，
    * 因此会继续播放。</p>
    */
   public static boolean shouldStopPlanetAmbientParticles() {
      return altitudeFade() >= CURRENT_PLANET_FADE_START;
   }

   private static void renderStars(float fade) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.depthMask(false);
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ONE, DestFactor.ZERO);
      Tesselator tesselator = Tesselator.getInstance();
      BufferBuilder buffer = tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      RandomSource random = RandomSource.create(1212761928L);
      int alpha = Mth.clamp((int)(fade * 255.0F), 0, 255);

      for (int i = 0; i < 1800; i++) {
         float cosTheta = random.nextFloat() * 2.0F - 1.0F;
         float sinTheta = Mth.sqrt(1.0F - cosTheta * cosTheta);
         float phi = random.nextFloat() * (float) (Math.PI * 2);
         Vector3f pos = new Vector3f(sinTheta * Mth.cos(phi), cosTheta, sinTheta * Mth.sin(phi)).mul(55.0F);
         Quaternionf rotation = new Quaternionf().rotateTo(new Vector3f(0.0F, 0.0F, -1.0F), pos);
         float size = 0.04F + random.nextFloat() * 0.055F;
         Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(rotation).mul(size);
         Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation).mul(size);
         int brightness = Mth.clamp((int)((0.22F + random.nextFloat() * 0.68F) * fade * 255.0F), 0, 255);
         addColorQuad(
            buffer,
            pos.x - right.x - up.x,
            pos.y - right.y - up.y,
            pos.z - right.z - up.z,
            pos.x + right.x - up.x,
            pos.y + right.y - up.y,
            pos.z + right.z - up.z,
            pos.x + right.x + up.x,
            pos.y + right.y + up.y,
            pos.z + right.z + up.z,
            pos.x - right.x + up.x,
            pos.y - right.y + up.y,
            pos.z - right.z + up.z,
            brightness,
            brightness,
            brightness,
            alpha
         );
      }

      BufferUploader.drawWithShader(buffer.buildOrThrow());
   }

   private static void renderSun(float timeOfDay, float fade) {
      if (!(fade <= 0.12F)) {
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, com.tairitsutek.newgc.client.compat.ShaderCompat.sunTexture(SUN_TEXTURE));
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade);
         RenderSystem.depthMask(false);
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.enableBlend();
         // 原版 sun.png 的太阳周围是纯黑背景，原版 LevelRenderer 用加法混合
         // 让黑色像素自然消失；必须保持一致，否则太空中会出现黑色方框。
         RenderSystem.blendFuncSeparate(
                 SourceFactor.SRC_ALPHA, DestFactor.ONE,
                 SourceFactor.ONE, DestFactor.ZERO);
         Matrix4fStack stack = RenderSystem.getModelViewStack();
         stack.pushMatrix();
         stack.rotateY((float)Math.toRadians(-90.0));
         stack.rotateX((float)Math.toRadians((double)(timeOfDay * 360.0F)));
         RenderSystem.applyModelViewMatrix();
         Tesselator tesselator = Tesselator.getInstance();
         BufferBuilder buffer = tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         buffer.addVertex(-30.0F, 100.0F, -30.0F).setUv(0.0F, 0.0F);
         buffer.addVertex(30.0F, 100.0F, -30.0F).setUv(1.0F, 0.0F);
         buffer.addVertex(30.0F, 100.0F, 30.0F).setUv(1.0F, 1.0F);
         buffer.addVertex(-30.0F, 100.0F, 30.0F).setUv(0.0F, 1.0F);
         BufferUploader.drawWithShader(buffer.buildOrThrow());
         stack.popMatrix();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
      }
   }

   private static void renderCurrentPlanetBelow(Minecraft mc, float fade) {
      if (!(fade <= 0.35F)) {
         ResourceLocation texture = iconFor(mc.level.dimension());
         if (texture != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.depthMask(false);
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            int alpha = Mth.clamp((int)((fade - 0.35F) / 0.65F * 255.0F), 0, 255);
            float size = 92.0F * currentPlanetScale();
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)alpha / 255.0F);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            addHorizontalTexturedQuad(buffer, size, -60.0F);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   private static float currentPlanetScale() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null && mc.player.getVehicle() instanceof RocketEntity rocket) {
         double var8 = Math.max(0.0, rocket.getY() - rocket.getStartY());
         double total = Math.max(1.0, RocketFlightProfile.orbitClimb(rocket.getTier()));
         float progress = (float)Mth.clamp(var8 / total, 0.0, 1.0);
         float shrink = (float)Math.pow((double)(1.0F - progress), 1.3);
         return Mth.clamp(0.18F + 0.82F * shrink, 0.18F, 1.0F);
      } else {
         return 1.0F;
      }
   }

   private static void renderNearbyBodies(Minecraft mc, float fade) {
      List<ResourceKey<Level>> neighbours = RocketDestinations.skyNeighbours(mc.level.dimension());
      if (!neighbours.isEmpty() && !(fade <= 0.15F)) {
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.depthMask(false);
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         int alpha = Mth.clamp((int)((fade - 0.15F) / 0.85F * 255.0F), 0, 255);

         for (int i = 0; i < neighbours.size() && i < BODY_AZIMUTHS.length; i++) {
            ResourceKey<Level> body = neighbours.get(i);
            ResourceLocation texture = iconFor(body);
            if (texture != null) {
               RenderSystem.setShaderTexture(0, texture);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)alpha / 255.0F);
               Tesselator tesselator = Tesselator.getInstance();
               BufferBuilder buffer = tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
               addTexturedQuad(buffer, 50.0F, bodySize(body), BODY_AZIMUTHS[i], BODY_ALTITUDES[i]);
               BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private static float bodySize(ResourceKey<Level> key) {
      String path = key.equals(Level.OVERWORLD) ? "earth" : key.location().getPath();
      float ratio = BODY_RADIUS_RATIOS.getOrDefault(path, 0.5F);
      return Math.max(0.12F, 0.45F * ratio);
   }

   private static ResourceLocation iconFor(ResourceKey<Level> key) {
      if (key == null) {
         return null;
      } else {
         String path = key.location().getPath();
         if (key.equals(Level.OVERWORLD)) {
            path = "earth";
         }

         return StarMapAssets.tex(path + "_icon.png");
      }
   }

   private static void addColoredQuad(
      BufferBuilder buffer, int alpha, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3
   ) {
      addColorQuad(buffer, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, 0, 0, 0, alpha);
   }

   private static void addColorQuad(
      BufferBuilder buffer,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      int r,
      int g,
      int b,
      int a
   ) {
      buffer.addVertex(x0, y0, z0).setColor(r, g, b, a);
      buffer.addVertex(x1, y1, z1).setColor(r, g, b, a);
      buffer.addVertex(x2, y2, z2).setColor(r, g, b, a);
      buffer.addVertex(x3, y3, z3).setColor(r, g, b, a);
   }

   private static void addHorizontalTexturedQuad(BufferBuilder buffer, float size, float y) {
      float half = size * 0.5F;
      buffer.addVertex(-half, y, -half).setUv(0.0F, 0.0F);
      buffer.addVertex(half, y, -half).setUv(1.0F, 0.0F);
      buffer.addVertex(half, y, half).setUv(1.0F, 1.0F);
      buffer.addVertex(-half, y, half).setUv(0.0F, 1.0F);
   }

   private static void addTexturedQuad(BufferBuilder buffer, float distance, float size, float azimuthDeg, float altitudeDeg) {
      float az = (float)Math.toRadians((double)azimuthDeg);
      float alt = (float)Math.toRadians((double)altitudeDeg);
      float cosAlt = (float)Math.cos((double)alt);
      Vector3f center = new Vector3f(
         distance * (float)Math.sin((double)az) * cosAlt, distance * (float)Math.sin((double)alt), distance * (float)Math.cos((double)az) * cosAlt
      );
      Vector3f dir = new Vector3f(center).normalize();
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      if (Math.abs(dir.y) > 0.99F) {
         up.set(0.0F, 0.0F, 1.0F);
      }

      Vector3f right = new Vector3f(dir).cross(up).normalize().mul(size);
      Vector3f localUp = new Vector3f(dir).cross(right).normalize().mul(size);
      Vector3f tl = new Vector3f(center).sub(right).add(localUp);
      Vector3f bl = new Vector3f(center).sub(right).sub(localUp);
      Vector3f br = new Vector3f(center).add(right).sub(localUp);
      Vector3f tr = new Vector3f(center).add(right).add(localUp);
      buffer.addVertex(tl.x, tl.y, tl.z).setUv(0.0F, 0.0F);
      buffer.addVertex(bl.x, bl.y, bl.z).setUv(0.0F, 1.0F);
      buffer.addVertex(br.x, br.y, br.z).setUv(1.0F, 1.0F);
      buffer.addVertex(tr.x, tr.y, tr.z).setUv(1.0F, 0.0F);
   }
}
