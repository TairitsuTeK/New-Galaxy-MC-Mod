package com.tairitsutek.newgc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tairitsutek.newgc.entity.RocketEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Galacticraft 新版模块化 OBJ 火箭渲染器。
 * <p>
 * 部件偏移与 {@code RocketEntityRenderer} 一致：
 * engine → booster → fins → body → cone。
 */
public class RocketRenderer extends EntityRenderer<RocketEntity> {

    private final RocketModel model;

    public RocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = RocketModel.get();
        this.shadowRadius = 0.9F;
    }

    @Override
    public void render(@NotNull RocketEntity entity, float entityYaw, float partialTicks,
                       @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer,
                       int packedLight) {
        poseStack.pushPose();

        // 高空没有方块光源，飞行中的火箭使用全亮光照。
        int light = isSelfIlluminated(entity) ? LightTexture.FULL_BRIGHT : packedLight;
        // 应用火箭的俯仰/偏航/滚转；粒子使用同一个四元数，因此尾焰会跟随姿态。
        poseStack.mulPose(entity.getOrientation(partialTicks));
        this.model.render(entity, poseStack, buffer, light, OverlayTexture.NO_OVERLAY);

        poseStack.popPose();

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** 倒计时、上升、轨道和漂流阶段让火箭保持可见亮度。 */
    private static boolean isSelfIlluminated(RocketEntity entity) {
        int state = entity.getState();
        return state == RocketEntity.STATE_COUNTDOWN
                || state == RocketEntity.STATE_ASCENT
                || state == RocketEntity.STATE_ORBIT
                || state == RocketEntity.STATE_DRIFT;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull RocketEntity entity) {
        return RocketModel.TEXTURE;
    }
}
