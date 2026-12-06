package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.entity.RocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Galacticraft 新版模块化 OBJ 火箭模型。
 * <p>
 * 模型和贴图来自 Galacticraft 的 {@code models/misc/rocket_*.obj} 与
 * {@code textures/obj/rocket.png}（MIT License）。引擎、助推器、尾翼、
 * 箭体和整流罩按 GC {@code RocketEntityRenderer} 的相对偏移依次绘制。
 */
public final class RocketModel {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID,
                    "textures/entity/gc_rocket_parts.png");
    private static final ResourceLocation TIER4_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID,
                    "textures/entity/tier4_rocket_parts.png");

    private static final RenderType RENDER_TYPE = RenderType.create(
            "newgc_rocket_obj",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.TRIANGLES,
            RenderType.TRANSIENT_BUFFER_SIZE,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.RENDERTYPE_ENTITY_CUTOUT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(TEXTURE, false, false))
                    .setTransparencyState(RenderType.NO_TRANSPARENCY)
                    .setCullState(RenderType.NO_CULL)
                    .setLightmapState(RenderType.LIGHTMAP)
                    .setOverlayState(RenderType.OVERLAY)
                    .createCompositeState(true));

    private static final RenderType RENDER_TYPE_TIER4 = RenderType.create(
            "newgc_rocket_tier4",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.TRIANGLES,
            RenderType.TRANSIENT_BUFFER_SIZE,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderType.RENDERTYPE_ENTITY_CUTOUT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(TIER4_TEXTURE, false, false))
                    .setTransparencyState(RenderType.NO_TRANSPARENCY)
                    .setCullState(RenderType.NO_CULL)
                    .setLightmapState(RenderType.LIGHTMAP)
                    .setOverlayState(RenderType.OVERLAY)
                    .createCompositeState(true));

    private static final RocketModel INSTANCE = new RocketModel();

    private final Map<String, ObjMesh> meshes = new HashMap<>();

    private RocketModel() {
    }

    public static RocketModel get() {
        return INSTANCE;
    }

    /**
     * 按 GC 新版的部件顺序绘制：engine → booster → fins → body → cone。
     * 低位从 0.4375 格开始，引擎底部约为 0.0625 格，不会陷入地面。
     */
    public void render(RocketEntity entity, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        this.render(entity.getTier(), pose, buffers, light, overlay);
    }

    /** 按等级绘制；四阶使用独立的高科技模型。 */
    public void render(int tier, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (tier >= 4) {
            this.renderTier4(pose, buffers, light, overlay);
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(RENDER_TYPE);

        pose.pushPose();
        // 最底部尾翼在原始局部位移下会低于地面 1/16 格；整体抬 1 像素。
        pose.translate(0.0F, 0.0625F, 0.0F);
        pose.translate(0.0F, 0.4375F, 0.0F);
        mesh("rocket_engine.obj").render(pose, consumer, light, overlay);

        pose.translate(0.0F, 0.5F, 0.0F);
        if (tier >= 2) {
            String booster = tier == 2 ? "rocket_thruster_tier_1.obj"
                    : "rocket_thruster_tier_2.obj";
            mesh(booster).render(pose, consumer, light, overlay);
        }
        mesh("rocket_fins.obj").render(pose, consumer, light, overlay);

        pose.translate(0.0F, 1.0F, 0.0F);
        mesh("rocket_body.obj").render(pose, consumer, light, overlay);

        pose.translate(0.0F, 1.75F, 0.0F);
        String cone = tier <= 1 ? "rocket_cone_basic.obj"
                : tier == 2 ? "rocket_cone_advanced.obj"
                : "rocket_cone_sloped.obj";
        mesh(cone).render(pose, consumer, light, overlay);
        pose.popPose();
    }

    //region 四阶重型模型
    private record UvRegion(float u0, float v0, float u1, float v1) {
    }

    private static final UvRegion T4_WHITE = new UvRegion(0.0F, 0.0F, 0.25F, 0.25F);
    private static final UvRegion T4_DARK = new UvRegion(0.25F, 0.0F, 0.5F, 0.25F);
    private static final UvRegion T4_ORANGE = new UvRegion(0.5F, 0.0F, 0.75F, 0.25F);
    private static final UvRegion T4_CYAN = new UvRegion(0.75F, 0.0F, 1.0F, 0.25F);
    private static final UvRegion T4_GLASS = new UvRegion(0.0F, 0.25F, 0.25F, 0.5F);
    private static final UvRegion T4_NOZZLE = new UvRegion(0.25F, 0.25F, 0.5F, 0.5F);

    /**
     * 四阶重型运载构型：加粗的中央箭体、四台较小的外置助推器、常规稳定翼和装甲环。
     * 保留与前三阶的区分，但不使用能量环、观察窗或夸张的 X 形大翼。
     */
    private void renderTier4(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        VertexConsumer consumer = buffers.getBuffer(RENDER_TYPE_TIER4);
        pose.pushPose();
        pose.translate(0.0F, 0.0625F, 0.0F);

        // 主引擎与推力环
        prism(pose, consumer, 0.0F, 0.0F, 0.12F, 0.82F, 0.56F, 0.34F, 12,
                T4_NOZZLE, T4_NOZZLE, light, overlay);
        prism(pose, consumer, 0.0F, 0.0F, 0.78F, 1.06F, 0.45F, 0.72F, 12,
                T4_DARK, T4_DARK, light, overlay);
        prism(pose, consumer, 0.0F, 0.0F, 1.02F, 1.18F, 0.77F, 0.77F, 12,
                T4_ORANGE, T4_ORANGE, light, overlay);

        // 主箭体：上宽下窄的金属白装甲
        prism(pose, consumer, 0.0F, 0.0F, 1.15F, 2.35F, 0.78F, 0.96F, 10,
                T4_WHITE, T4_WHITE, light, overlay);
        prism(pose, consumer, 0.0F, 0.0F, 2.30F, 2.42F, 0.99F, 0.99F, 10,
                T4_ORANGE, T4_ORANGE, light, overlay);
        prism(pose, consumer, 0.0F, 0.0F, 2.42F, 3.72F, 0.96F, 0.62F, 10,
                T4_WHITE, T4_WHITE, light, overlay);

        // 上部装甲带与设备舱
        prism(pose, consumer, 0.0F, 0.0F, 3.70F, 3.82F, 0.64F, 0.60F, 10,
                T4_DARK, T4_DARK, light, overlay);

        // 流线型鼻锥与能量尖端
        prism(pose, consumer, 0.0F, 0.0F, 3.80F, 5.12F, 0.60F, 0.16F, 12,
                T4_WHITE, T4_WHITE, light, overlay);
        prism(pose, consumer, 0.0F, 0.0F, 5.10F, 5.38F, 0.16F, 0.0F, 12,
                T4_ORANGE, T4_ORANGE, light, overlay);

        // 四台外置推进舱
        for (int i = 0; i < 4; i++) {
            float angle = (float) (Math.PI * 0.25D + Math.PI * 0.5D * i);
            float cx = (float) Math.cos(angle) * 0.92F;
            float cz = (float) Math.sin(angle) * 0.92F;
            prism(pose, consumer, cx, cz, 0.20F, 0.52F, 0.24F, 0.20F, 8,
                    T4_NOZZLE, T4_NOZZLE, light, overlay);
            prism(pose, consumer, cx, cz, 0.48F, 2.75F, 0.20F, 0.24F, 8,
                    T4_WHITE, T4_WHITE, light, overlay);
            prism(pose, consumer, cx, cz, 1.18F, 1.30F, 0.255F, 0.255F, 8,
                    T4_ORANGE, T4_ORANGE, light, overlay);
            prism(pose, consumer, cx, cz, 2.52F, 2.64F, 0.255F, 0.255F, 8,
                    T4_ORANGE, T4_ORANGE, light, overlay);

            // 推进舱与主箭体之间的连接翼
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(angle));
            box(pose, consumer, 0.55F, 1.52F, -0.075F, 0.92F, 1.72F, 0.075F,
                    T4_DARK, light, overlay);
            pose.popPose();
        }

        // 四片常规稳定翼，保持重型运载火箭的轮廓
        for (int i = 0; i < 4; i++) {
            float angle = (float) (Math.PI * 0.5D * i);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(angle));
            box(pose, consumer, 0.58F, 0.45F, -0.055F, 1.28F, 0.68F, 0.055F,
                    T4_DARK, light, overlay);
            box(pose, consumer, 0.60F, 0.68F, -0.04F, 0.95F, 0.92F, 0.04F,
                    T4_ORANGE, light, overlay);
            pose.popPose();
        }

        // 顶部保留简洁的机械测距杆，不再使用长能量天线
        prism(pose, consumer, 0.0F, 0.0F, 5.32F, 5.58F, 0.035F, 0.035F, 6,
                T4_DARK, T4_DARK, light, overlay);

        pose.popPose();
    }


    private static void prism(PoseStack pose, VertexConsumer consumer,
                              float cx, float cz, float y0, float y1,
                              float r0, float r1, int sides,
                              UvRegion sideRegion, UvRegion capRegion,
                              int light, int overlay) {
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2.0D * i / sides;
            double a1 = Math.PI * 2.0D * (i + 1) / sides;
            float x00 = cx + (float) Math.cos(a0) * r0;
            float z00 = cz + (float) Math.sin(a0) * r0;
            float x01 = cx + (float) Math.cos(a1) * r0;
            float z01 = cz + (float) Math.sin(a1) * r0;
            float x10 = cx + (float) Math.cos(a0) * r1;
            float z10 = cz + (float) Math.sin(a0) * r1;
            float x11 = cx + (float) Math.cos(a1) * r1;
            float z11 = cz + (float) Math.sin(a1) * r1;
            float nx = (float) ((Math.cos(a0) + Math.cos(a1)) * 0.5D);
            float nz = (float) ((Math.sin(a0) + Math.sin(a1)) * 0.5D);
            float u0 = sideRegion.u0 + (sideRegion.u1 - sideRegion.u0) * i / sides;
            float u1 = sideRegion.u0 + (sideRegion.u1 - sideRegion.u0) * (i + 1) / sides;

            tier4Vertex(last, consumer, x00, y0, z00, u0, sideRegion.v1,
                    nx, 0.0F, nz, light, overlay);
            tier4Vertex(last, consumer, x01, y0, z01, u1, sideRegion.v1,
                    nx, 0.0F, nz, light, overlay);
            tier4Vertex(last, consumer, x11, y1, z11, u1, sideRegion.v0,
                    nx, 0.0F, nz, light, overlay);
            tier4Vertex(last, consumer, x00, y0, z00, u0, sideRegion.v1,
                    nx, 0.0F, nz, light, overlay);
            tier4Vertex(last, consumer, x11, y1, z11, u1, sideRegion.v0,
                    nx, 0.0F, nz, light, overlay);
            tier4Vertex(last, consumer, x10, y1, z10, u0, sideRegion.v0,
                    nx, 0.0F, nz, light, overlay);
        }

        if (r0 > 0.0001F) {
            cap(pose, consumer, cx, y0, cz, r0, sides, capRegion,
                    -1.0F, light, overlay, false);
        }
        if (r1 > 0.0001F) {
            cap(pose, consumer, cx, y1, cz, r1, sides, capRegion,
                    1.0F, light, overlay, true);
        }
    }

    private static void cap(PoseStack pose, VertexConsumer consumer,
                            float cx, float y, float cz, float radius, int sides,
                            UvRegion region, float normalY, int light, int overlay,
                            boolean top) {
        PoseStack.Pose last = pose.last();
        float centerU = (region.u0 + region.u1) * 0.5F;
        float centerV = (region.v0 + region.v1) * 0.5F;
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2.0D * i / sides;
            double a1 = Math.PI * 2.0D * (i + 1) / sides;
            float x0 = cx + (float) Math.cos(a0) * radius;
            float z0 = cz + (float) Math.sin(a0) * radius;
            float x1 = cx + (float) Math.cos(a1) * radius;
            float z1 = cz + (float) Math.sin(a1) * radius;
            float u0 = region.u0 + (region.u1 - region.u0) * i / sides;
            float u1 = region.u0 + (region.u1 - region.u0) * (i + 1) / sides;
            float v = top ? region.v0 : region.v1;

            tier4Vertex(last, consumer, cx, y, cz, centerU, centerV,
                    0.0F, normalY, 0.0F, light, overlay);
            tier4Vertex(last, consumer, x0, y, z0, u0, v,
                    0.0F, normalY, 0.0F, light, overlay);
            tier4Vertex(last, consumer, x1, y, z1, u1, v,
                    0.0F, normalY, 0.0F, light, overlay);
        }
    }


    private static void box(PoseStack pose, VertexConsumer consumer,
                            float x0, float y0, float z0,
                            float x1, float y1, float z1,
                            UvRegion region, int light, int overlay) {
        PoseStack.Pose last = pose.last();
        float u0 = region.u0;
        float v0 = region.v0;
        float u1 = region.u1;
        float v1 = region.v1;

        quad(last, consumer, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1,
                u0, v1, u1, v1, u1, v0, u0, v0, 0.0F, 0.0F, 1.0F, light, overlay);
        quad(last, consumer, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0,
                u0, v1, u1, v1, u1, v0, u0, v0, 0.0F, 0.0F, -1.0F, light, overlay);
        quad(last, consumer, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1,
                u0, v1, u1, v1, u1, v0, u0, v0, 1.0F, 0.0F, 0.0F, light, overlay);
        quad(last, consumer, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0,
                u0, v1, u1, v1, u1, v0, u0, v0, -1.0F, 0.0F, 0.0F, light, overlay);
        quad(last, consumer, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                u0, v1, u1, v1, u1, v0, u0, v0, 0.0F, 1.0F, 0.0F, light, overlay);
        quad(last, consumer, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1,
                u0, v1, u1, v1, u1, v0, u0, v0, 0.0F, -1.0F, 0.0F, light, overlay);
    }

    private static void quad(PoseStack.Pose last, VertexConsumer consumer,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float u2, float v2, float u3, float v3,
                             float nx, float ny, float nz, int light, int overlay) {
        tier4Vertex(last, consumer, x0, y0, z0, u0, v0, nx, ny, nz, light, overlay);
        tier4Vertex(last, consumer, x1, y1, z1, u1, v1, nx, ny, nz, light, overlay);
        tier4Vertex(last, consumer, x2, y2, z2, u2, v2, nx, ny, nz, light, overlay);
        tier4Vertex(last, consumer, x0, y0, z0, u0, v0, nx, ny, nz, light, overlay);
        tier4Vertex(last, consumer, x2, y2, z2, u2, v2, nx, ny, nz, light, overlay);
        tier4Vertex(last, consumer, x3, y3, z3, u3, v3, nx, ny, nz, light, overlay);
    }

    private static void tier4Vertex(PoseStack.Pose last, VertexConsumer consumer,
                                    float x, float y, float z, float u, float v,
                                    float nx, float ny, float nz,
                                    int light, int overlay) {
        consumer.addVertex(last, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(last, nx, ny, nz);
    }


    private ObjMesh mesh(String file) {
        return meshes.computeIfAbsent(file, name -> {
            try {
                return load(ResourceLocation.fromNamespaceAndPath(
                        NewGalaxyMain.MODID, "models/misc/" + name));
            } catch (Exception e) {
                NewGalaxyMain.LOGGER.error("Failed to load rocket OBJ {}", name, e);
                return ObjMesh.EMPTY;
            }
        });
    }

    private static final class ObjMesh {
        static final ObjMesh EMPTY = new ObjMesh(List.of());

        private final List<Triangle> triangles;

        private ObjMesh(List<Triangle> triangles) {
            this.triangles = triangles;
        }

        void render(PoseStack pose, VertexConsumer consumer, int light, int overlay) {
            for (Triangle triangle : triangles) {
                emit(pose, consumer, triangle.a, light, overlay);
                emit(pose, consumer, triangle.b, light, overlay);
                emit(pose, consumer, triangle.c, light, overlay);
            }
        }

        private static void emit(PoseStack pose, VertexConsumer consumer, Vertex vertex,
                                 int light, int overlay) {
            PoseStack.Pose last = pose.last();
            consumer.addVertex(last, vertex.x, vertex.y, vertex.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(vertex.u, vertex.v)
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(last, vertex.nx, vertex.ny, vertex.nz);
        }
    }

    private record Vertex(float x, float y, float z, float u, float v,
                          float nx, float ny, float nz) {
    }

    private record Triangle(Vertex a, Vertex b, Vertex c) {
    }

    private static ObjMesh load(ResourceLocation resource) throws Exception {
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        List<Triangle> triangles = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Minecraft.getInstance().getResourceManager()
                        .getResourceOrThrow(resource).open(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "v" -> positions.add(new float[]{
                            Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3])});
                    case "vt" -> uvs.add(new float[]{
                            Float.parseFloat(parts[1]),
                            parts.length > 2 ? Float.parseFloat(parts[2]) : 0.0F});
                    case "vn" -> normals.add(new float[]{
                            Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3])});
                    case "f" -> addFace(positions, uvs, normals, triangles, parts);
                    default -> {
                    }
                }
            }
        }
        return new ObjMesh(triangles);
    }

    private static void addFace(List<float[]> positions, List<float[]> uvs,
                                List<float[]> normals, List<Triangle> triangles,
                                String[] parts) {
        int count = parts.length - 1;
        if (count < 3) {
            return;
        }
        int[] posIdx = new int[count];
        int[] uvIdx = new int[count];
        int[] normIdx = new int[count];
        for (int i = 0; i < count; i++) {
            String[] ref = parts[i + 1].split("/", -1);
            posIdx[i] = resolve(ref[0], positions.size());
            uvIdx[i] = ref.length > 1 && !ref[1].isEmpty()
                    ? resolve(ref[1], uvs.size()) : -1;
            normIdx[i] = ref.length > 2 && !ref[2].isEmpty()
                    ? resolve(ref[2], normals.size()) : -1;
        }

        Vector3f faceNormal = null;
        for (int i = 0; i < count; i++) {
            if (normIdx[i] < 0) {
                faceNormal = normal(positions.get(posIdx[0]),
                        positions.get(posIdx[1]), positions.get(posIdx[2]));
                break;
            }
        }

        for (int i = 1; i < count - 1; i++) {
            triangles.add(new Triangle(
                    vertex(positions, uvs, normals, posIdx[0], uvIdx[0],
                            normIdx[0], faceNormal),
                    vertex(positions, uvs, normals, posIdx[i], uvIdx[i],
                            normIdx[i], faceNormal),
                    vertex(positions, uvs, normals, posIdx[i + 1], uvIdx[i + 1],
                            normIdx[i + 1], faceNormal)));
        }
    }

    private static Vertex vertex(List<float[]> positions, List<float[]> uvs,
                                 List<float[]> normals, int posIdx, int uvIdx,
                                 int normIdx, Vector3f fallbackNormal) {
        float[] p = positions.get(posIdx);
        float u = uvIdx >= 0 ? uvs.get(uvIdx)[0] : 0.0F;
        float v = uvIdx >= 0 ? 1.0F - uvs.get(uvIdx)[1] : 0.0F;
        Vector3f n = normIdx >= 0
                ? new Vector3f(normals.get(normIdx)[0], normals.get(normIdx)[1],
                        normals.get(normIdx)[2])
                : (fallbackNormal == null ? new Vector3f(0.0F, 1.0F, 0.0F) : fallbackNormal);
        return new Vertex(p[0], p[1], p[2], u, v, n.x(), n.y(), n.z());
    }

    private static Vector3f normal(float[] a, float[] b, float[] c) {
        Vector3f n = new Vector3f(b[0] - a[0], b[1] - a[1], b[2] - a[2])
                .cross(new Vector3f(c[0] - a[0], c[1] - a[1], c[2] - a[2]));
        if (n.lengthSquared() < 1.0E-8F) {
            return new Vector3f(0.0F, 1.0F, 0.0F);
        }
        return n.normalize();
    }

    private static int resolve(String token, int size) {
        int index = Integer.parseInt(token);
        return index < 0 ? size + index : index - 1;
    }
}
