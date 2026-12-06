package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.block.RocketAssemblerBlock;
import com.tairitsutek.newgc.block.entity.RocketAssemblerBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Galacticraft 风格的火箭工作台渲染器：方块底座负责外壳，顶部机械臂由模型层绘制。
 */
public class RocketAssemblerRenderer implements BlockEntityRenderer<RocketAssemblerBlockEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "rocket_assembler"),
            "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NewGalaxyMain.MODID, "textures/model/rocket_assembler.png");

    private final ModelPart top;
    private final ModelPart plierArm;
    private final ModelPart plierSmallArm;
    private final ModelPart drillArm;
    private final ModelPart drillTool;
    private final ModelPart flashlightArm;
    private final ModelPart flashlight;
    private final ModelPart display;

    public RocketAssemblerRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(LAYER);
        this.top = root.getChild("top");
        this.plierArm = root.getChild("plier_arm");
        this.plierSmallArm = root.getChild("plier_small_arm");
        this.drillArm = root.getChild("drill_arm");
        this.drillTool = root.getChild("drill_tool");
        this.flashlightArm = root.getChild("flashlight_arm");
        this.flashlight = root.getChild("flashlight");
        this.display = root.getChild("display");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("top",
                CubeListBuilder.create().texOffs(0, 32)
                        .addBox(2.0F, -4.0F, -14.0F, 12, 4, 12, CubeDeformation.NONE),
                PartPose.rotation(Mth.PI, 0.0F, 0.0F));

        root.addOrReplaceChild("plier_arm",
                CubeListBuilder.create().texOffs(48, 32)
                        .addBox(-2.0F, -15.0F, -4.0F, 4, 16, 4, CubeDeformation.NONE),
                PartPose.rotation(157.5F * Mth.DEG_TO_RAD, 0.0F, 0.0F));

        PartDefinition plierSmallArm = root.addOrReplaceChild("plier_small_arm",
                CubeListBuilder.create().texOffs(48, 0)
                        .addBox(-1.0F, -12.0F, -1.0F, 2, 13, 2, CubeDeformation.NONE),
                PartPose.rotation(Mth.PI, 0.0F, 0.0F));
        plierSmallArm.addOrReplaceChild("pliers",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-2.0F, -2.0F, 12.01F, 4, 4, 3, CubeDeformation.NONE),
                PartPose.rotation(Mth.HALF_PI, Mth.PI, 0.0F));

        PartDefinition drillArm = root.addOrReplaceChild("drill_arm",
                CubeListBuilder.create().texOffs(48, 0)
                        .addBox(-1.0F, -14.0F, -1.0F, 2, 14, 2, CubeDeformation.NONE),
                PartPose.rotation(202.5F * Mth.DEG_TO_RAD, 0.0F, 0.0F));
        PartDefinition drillTool = root.addOrReplaceChild("drill_tool",
                CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-2.0F, -2.0F, -2.0F, 4, 8, 4, CubeDeformation.NONE),
                PartPose.rotation(Mth.HALF_PI, Mth.PI, 0.0F));
        drillTool.addOrReplaceChild("drill_bit",
                CubeListBuilder.create().texOffs(0, 6)
                        .addBox(0.0F, 6.0F, -0.5F, 0, 4, 1, CubeDeformation.NONE),
                PartPose.ZERO);

        PartDefinition flashlightArm = root.addOrReplaceChild("flashlight_arm",
                CubeListBuilder.create().texOffs(56, 0)
                        .addBox(-1.0F, -14.0F, -0.5F, 1, 14, 1, CubeDeformation.NONE),
                PartPose.rotation(0.0F, 0.0F, 202.5F * Mth.DEG_TO_RAD));
        PartDefinition flashlight = root.addOrReplaceChild("flashlight",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-2.0F, -1.0F, -1.0F, 4, 2, 2, CubeDeformation.NONE),
                PartPose.rotation(0.0F, 0.0F, Mth.PI));
        flashlight.addOrReplaceChild("light",
                CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-4.0F, -2.0F, -2.0F, 2, 4, 4, CubeDeformation.NONE),
                PartPose.ZERO);

        root.addOrReplaceChild("display",
                CubeListBuilder.create().texOffs(16, 48)
                        .addBox(0.0F, -6.0F, -4.0F, 1, 6, 8, CubeDeformation.NONE),
                PartPose.rotation(0.0F, 0.0F, 202.5F * Mth.DEG_TO_RAD));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(@NotNull RocketAssemblerBlockEntity blockEntity, float partialTick,
                       @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (blockEntity.getLevel() == null) {
            return;
        }
        int light = LevelRenderer.getLightColor(blockEntity.getLevel(),
                blockEntity.getBlockPos().above());
        Direction facing = blockEntity.getBlockState().getValue(RocketAssemblerBlock.FACING);

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.0F, 0.0F);
        poseStack.rotateAround(Axis.YP.rotationDegrees(90.0F - facing.toYRot()),
                0.5F, 0.0F, 0.5F);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        this.top.render(poseStack, consumer, light, packedOverlay);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.0F);
        this.plierArm.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(40.0F));
        poseStack.translate(0.5F, 0.55F, -0.69F);
        this.plierSmallArm.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.875F);
        this.drillArm.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.875F, 1.25F);
        this.drillTool.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.125F, 0.0F, 0.5F);
        this.flashlightArm.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(-20.0F));
        poseStack.translate(-0.4375F, 0.75F, 0.5F);
        this.flashlight.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(1.0F, 0.0F, 0.5F);
        this.display.render(poseStack, consumer, light, packedOverlay);
        poseStack.popPose();

        poseStack.popPose();
    }
}

