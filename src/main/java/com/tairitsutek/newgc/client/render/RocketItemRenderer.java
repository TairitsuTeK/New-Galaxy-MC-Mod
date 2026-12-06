package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tairitsutek.newgc.block.MachinesBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * 火箭物品的 3D 渲染器。
 * 物品栏中使用 Galacticraft 同款的缓慢旋转预览，手持时使用立体火箭模型。
 */
public class RocketItemRenderer extends BlockEntityWithoutLevelRenderer {

    public RocketItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext context,
                             @NotNull PoseStack pose, @NotNull MultiBufferSource buffers,
                             int light, int overlay) {
        int tier = tierOf(stack);
        pose.pushPose();

        switch (context) {
            case THIRD_PERSON_LEFT_HAND -> {
                pose.mulPose(Axis.XP.rotation(Mth.HALF_PI - 0.2F));
                pose.mulPose(Axis.ZN.rotation(Mth.HALF_PI - 0.4F));
                pose.mulPose(Axis.YP.rotation(Mth.PI));
                pose.translate(-0.4F, 0.0F, 0.5F);
            }
            case THIRD_PERSON_RIGHT_HAND -> {
                pose.mulPose(Axis.XP.rotation(Mth.HALF_PI - 0.2F));
                pose.mulPose(Axis.ZN.rotation(Mth.HALF_PI + 0.2F));
                pose.mulPose(Axis.YP.rotation(Mth.PI));
                pose.translate(0.1F, -1.6F, 0.5F);
            }
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
                pose.scale(2.0F, 2.0F, 2.0F);
                pose.mulPose(Axis.YP.rotationDegrees(45.0F));
                pose.mulPose(Axis.XP.rotation(Mth.HALF_PI + 0.2F));
                pose.mulPose(Axis.ZN.rotation(0.65F));
                pose.translate(0.5F, -2.0F, -2.0F);
            }
            case GUI -> {
                pose.translate(0.7F, 0.35F, 0.0F);
                pose.scale(0.25F, 0.25F, 0.25F);
                pose.mulPose(Axis.ZP.rotationDegrees(55.0F));
                pose.mulPose(Axis.XP.rotationDegrees(45.0F));
                long time = Minecraft.getInstance().level != null
                        ? Minecraft.getInstance().level.getGameTime()
                        : System.currentTimeMillis() / 50L;
                pose.mulPose(Axis.YP.rotation(time * 0.06666667F));
            }
            case FIXED -> {
                pose.translate(0.5F, 0.0F, 0.4F);
                pose.scale(0.25F, 0.25F, 0.25F);
            }
            case GROUND -> {
                pose.translate(0.5F, 0.5F, 0.5F);
                pose.scale(0.2F, 0.2F, 0.2F);
            }
            default -> {
                pose.translate(0.5F, 0.5F, 0.5F);
                pose.scale(0.2F, 0.2F, 0.2F);
            }
        }

        RocketModel.get().render(tier, pose, buffers, light, overlay);
        pose.popPose();
    }

    public static int tierOf(ItemStack stack) {
        if (stack.is(MachinesBlock.TIER4_ROCKET_ITEM.get())) {
            return 4;
        }
        if (stack.is(MachinesBlock.TIER3_ROCKET_ITEM.get())) {
            return 3;
        }
        if (stack.is(MachinesBlock.TIER2_ROCKET_ITEM.get())) {
            return 2;
        }
        return 1;
    }
}
