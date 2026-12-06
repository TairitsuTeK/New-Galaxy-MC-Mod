package com.tairitsutek.newgc.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.block.PlanetsBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 月壤足迹。只在客户端生成和绘制，使用原版风格的灰色脚印贴片。
 * 脚印沿玩家朝向交替落在左右脚位置，并随时间淡出。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class MoonFootprintClient {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NewGalaxyMain.MODID, "textures/misc/footprint.png");
    private static final int MAX_AGE = 1600;
    private static final double STEP_DISTANCE = 0.35D;
    private static final float HALF_SIZE = 0.22F;

    private static final List<Footprint> FOOTPRINTS = new ArrayList<>();
    private static double lastX;
    private static double lastZ;
    private static boolean hasLast;
    private static int footSide = 1;
    private static ResourceKey<Level> lastDimension;

    private MoonFootprintClient() {
    }
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            FOOTPRINTS.clear();
            hasLast = false;
            return;
        }

        if (!level.dimension().equals(lastDimension)) {
            FOOTPRINTS.clear();
            lastDimension = level.dimension();
            hasLast = false;
        }

        FOOTPRINTS.removeIf(print -> ++print.age > MAX_AGE);

        if (!player.onGround()
                || player.isSpectator()
                || player.getAbilities().flying
                || player.getVehicle() != null) {
            hasLast = false;
            return;
        }

        BlockPos below = player.blockPosition().below();
        BlockState state = level.getBlockState(below);
        if (!state.is(PlanetsBlock.MOON_SOIL.get())) {
            hasLast = false;
            return;
        }

        if (!hasLast) {
            lastX = player.getX();
            lastZ = player.getZ();
            hasLast = true;
            return;
        }

        double dx = player.getX() - lastX;
        double dz = player.getZ() - lastZ;
        if (dx * dx + dz * dz < STEP_DISTANCE * STEP_DISTANCE) {
            return;
        }

        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double offset = footSide * 0.16D;
        double x = player.getX() + Math.cos(yaw) * offset;
        double z = player.getZ() + Math.sin(yaw) * offset;
        FOOTPRINTS.add(new Footprint(x, below.getY() + 1.002D, z, player.getYRot()));

        footSide = -footSide;
        lastX = player.getX();
        lastZ = player.getZ();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || FOOTPRINTS.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        for (Footprint print : FOOTPRINTS) {
            float alpha = 1.0F - print.age / (float) MAX_AGE;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);

            float angle = print.rotation * Mth.DEG_TO_RAD;
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            Matrix4f matrix = pose.last().pose();

            BufferBuilder buffer = Tesselator.getInstance().begin(
                    VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            addVertex(buffer, matrix, print, -HALF_SIZE, -HALF_SIZE, 0.0F, 1.0F, cos, sin);
            addVertex(buffer, matrix, print, HALF_SIZE, -HALF_SIZE, 1.0F, 1.0F, cos, sin);
            addVertex(buffer, matrix, print, HALF_SIZE, HALF_SIZE, 1.0F, 0.0F, cos, sin);
            addVertex(buffer, matrix, print, -HALF_SIZE, HALF_SIZE, 0.0F, 0.0F, cos, sin);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void addVertex(BufferBuilder buffer, Matrix4f matrix, Footprint print,
                                  float x, float z, float u, float v, float cos, float sin) {
        float rx = x * cos - z * sin;
        float rz = x * sin + z * cos;
        buffer.addVertex(matrix,
                        (float) print.x + rx,
                        (float) print.y,
                        (float) print.z + rz)
                .setUv(u, v);
    }

    private static final class Footprint {
        private final double x;
        private final double y;
        private final double z;
        private final float rotation;
        private int age;

        private Footprint(double x, double y, double z, float rotation) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.rotation = rotation;
        }
    }
}

