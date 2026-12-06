package com.tairitsutek.newgc.mixin;

import com.tairitsutek.newgc.block.MachinesBlock;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 手持火箭时让玩家双手举火箭并保持半蹲姿势。
 * <p>
 * 只改客户端模型，不改变碰撞箱、移动速度或实际潜行状态。
 */
@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModelRocketHold {

    @Shadow public ModelPart body;
    @Shadow public ModelPart head;
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart rightLeg;
    @Shadow public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At("TAIL"))
    private void newgc$holdRocketPose(LivingEntity entity, float limbSwing,
                                       float limbSwingAmount, float ageInTicks,
                                       float netHeadYaw, float headPitch,
                                       CallbackInfo ci) {
        if (!(entity instanceof Player player) || !isHoldingRocket(player)) {
            return;
        }

        // 双手抬起，掌心向中间，形成托举火箭的姿势。
        this.rightArm.xRot = -2.25F;
        this.leftArm.xRot = -2.25F;
        this.rightArm.yRot = -0.18F;
        this.leftArm.yRot = 0.18F;
        this.rightArm.zRot = 0.12F;
        this.leftArm.zRot = -0.12F;

        // 半蹲：躯干前倾、身体下压、双腿前后错开；实际 Pose 仍为站立。
        if (!player.isCrouching()) {
            this.body.xRot = 0.28F;
            this.body.y = 1.8F;
            this.head.y = 2.4F;
            this.rightArm.y = 3.5F;
            this.leftArm.y = 3.5F;
            this.rightLeg.y = 12.1F;
            this.leftLeg.y = 12.1F;
            this.rightLeg.z = 2.5F;
            this.leftLeg.z = 2.5F;
            this.rightLeg.xRot = -0.12F;
            this.leftLeg.xRot = 0.12F;
        }
    }

    private static boolean isHoldingRocket(Player player) {
        return isRocket(player.getMainHandItem()) || isRocket(player.getOffhandItem());
    }

    private static boolean isRocket(ItemStack stack) {
        return stack.is(MachinesBlock.ROCKET_ITEM.get())
                || stack.is(MachinesBlock.TIER2_ROCKET_ITEM.get())
                || stack.is(MachinesBlock.TIER3_ROCKET_ITEM.get())
                || stack.is(MachinesBlock.TIER4_ROCKET_ITEM.get());
    }
}
