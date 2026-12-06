package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.event.oxygen.ModAttachments;
import com.tairitsutek.newgc.inventory.GearInventory;
import com.tairitsutek.newgc.item.WearablesItem;
import com.tairitsutek.newgc.menu.GearLayout;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

/**
 * 氧气面罩的透明玻璃罩。只在玩家装备栏面罩槽（或头部）确实有面罩时渲染。
 */
public class OxygenMaskGlassLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            NewGalaxyMain.MODID, "textures/entity/oxygen_mask_glass.png");
    private final ModelPart glass;

    public OxygenMaskGlassLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("glass", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-5.0F, -9.0F, -5.0F, 10, 10, 10,
                                new CubeDeformation(0.18F)),
                PartPose.ZERO);
        this.glass = root.bake(64, 32).getChild("glass");
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light,
                       @NotNull AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!hasMask(player)) {
            return;
        }
        if (!(this.getParentModel() instanceof HumanoidModel<?> humanoid)) {
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        this.glass.copyFrom(humanoid.head);
        this.glass.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }

    private static boolean hasMask(AbstractClientPlayer player) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(WearablesItem.OXYGEN_MASK.get())) {
            return true;
        }
        GearInventory gear = player.getData(ModAttachments.GEAR.get());
        return gear.getItem(GearLayout.OXYGEN_MASK).is(WearablesItem.OXYGEN_MASK.get());
    }
}
