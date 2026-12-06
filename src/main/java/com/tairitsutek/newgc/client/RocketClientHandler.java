package com.tairitsutek.newgc.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.entity.RocketEntity;
import com.tairitsutek.newgc.gui.StarMapScreen;
import com.tairitsutek.newgc.network.RocketControlPacket;
import com.tairitsutek.newgc.network.RocketLaunchPacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 火箭客户端交互：
 * <ul>
 *     <li>进入火箭后自动切到第三人称；</li>
 *     <li>按空格（跳跃键）发射。</li>
 * </ul>
 * 创造模式飞行在服务端由 {@link RocketEntity} 禁用，这里只负责视角与输入。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public class RocketClientHandler {

    /** 上一 tick 跳跃键是否按下，用于检测“按下瞬间”。 */
    private static boolean jumpWasDown;
    private static boolean cameraOverridden;
    private static CameraType cameraBeforeRide = CameraType.FIRST_PERSON;
    /** 上一次发送给服务端的控制位掩码。 */
    private static int lastControlMask;

    /** 骑乘火箭时第三人称相机额外拉远的距离。 */
    private static final float ROCKET_CAMERA_DISTANCE_BONUS = 3.0F;

    /**
     * 骑乘火箭时把第三人称相机稍微拉远，避免火箭模型占满屏幕。
     * 只在第三人称视角触发；第一人称不受影响。
     */
    @SubscribeEvent
    public static void onCalculateCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (event.getCamera().getEntity() instanceof Player player
                && player.getVehicle() instanceof RocketEntity) {
            event.setDistance(event.getDistance() + ROCKET_CAMERA_DISTANCE_BONUS);
        }
    }

    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            lastControlMask = 0;
            return;
        }
        if (!(mc.player.getVehicle() instanceof RocketEntity)) {
            lastControlMask = 0;
            return;
        }
        if (mc.screen != null) {
            // 打开星图/储物舱/聊天时暂停飞行控制。
            lastControlMask = 0;
            return;
        }

        // 骑乘时 Q/E 改为翻滚：消费掉原版的丢弃/背包按键，避免误触。
        while (mc.options.keyDrop.consumeClick()) {
            // 由火箭控制处理
        }
        while (mc.options.keyInventory.consumeClick()) {
            // 由火箭控制处理
        }

        int mask = 0;
        if (mc.options.keyUp.isDown()) {
            mask |= RocketEntity.CONTROL_FORWARD;
        }
        if (mc.options.keyDown.isDown()) {
            mask |= RocketEntity.CONTROL_BACK;
        }
        if (mc.options.keyLeft.isDown()) {
            mask |= RocketEntity.CONTROL_LEFT;
        }
        if (mc.options.keyRight.isDown()) {
            mask |= RocketEntity.CONTROL_RIGHT;
        }
        if (mc.options.keyDrop.isDown()) {
            mask |= RocketEntity.CONTROL_ROLL_LEFT;
        }
        if (mc.options.keyInventory.isDown()) {
            mask |= RocketEntity.CONTROL_ROLL_RIGHT;
        }

        // 按住时持续发送；松开后补发一次 0，让服务端立即停止旋转。
        if (mask != 0 || mask != lastControlMask) {
            PacketDistributor.sendToServer(new RocketControlPacket(mask));
            lastControlMask = mask;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            jumpWasDown = false;
            cameraOverridden = false;
            return;
        }

        RocketEntity rocket = mc.player.getVehicle() instanceof RocketEntity riding ? riding : null;
        boolean jumpDown = mc.options.keyJump.isDown();

        if (rocket != null) {
            // 上升阶段分 tick 预加载星图图标/文字，避免到轨道瞬间集中加载造成卡顿。
            StarMapPrewarm.tick(rocket);
        }

        if (rocket == null) {
            if (cameraOverridden) {
                mc.options.setCameraType(cameraBeforeRide);
                cameraOverridden = false;
            }
            jumpWasDown = jumpDown;
            return;
        }

        // 服务端倒计时结束或玩家主动漂流后，关闭仍打开的星图，让玩家看到漂流 HUD。
        if (rocket.getState() == RocketEntity.STATE_DRIFT
                && mc.screen instanceof StarMapScreen) {
            mc.setScreen(null);
        }

        // 进入火箭：记录原视角并强制第三人称
        if (!cameraOverridden) {
            cameraBeforeRide = mc.options.getCameraType();
            cameraOverridden = true;
        }
        if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }

        // 空格：只在按下的那一 tick 发送一次点火请求
        if (jumpDown && !jumpWasDown && mc.screen == null) {
            PacketDistributor.sendToServer(new RocketLaunchPacket());
        }
        jumpWasDown = jumpDown;
    }

    /**
     * 火箭进入轨道后由服务端通知：自动打开星图，进入“轨道跃迁模式”。
     */
    public static void openStarMapInOrbit() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        // 实体状态同步包可能比自定义包稍晚到达，这里只校验“是否坐在火箭里”；
        // 真正的跃迁条件由服务端复核。
        if (!(mc.player.getVehicle() instanceof RocketEntity)) {
            return;
        }
        if (mc.screen == null) {
            mc.setScreen(new StarMapScreen(true));
        }
    }
}
