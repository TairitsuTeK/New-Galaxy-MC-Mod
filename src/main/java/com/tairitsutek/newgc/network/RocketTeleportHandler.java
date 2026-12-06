package com.tairitsutek.newgc.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.entity.ModEntities;
import com.tairitsutek.newgc.entity.RocketDestinations;
import com.tairitsutek.newgc.entity.RocketEntity;
import com.tairitsutek.newgc.space.LandingSpotFinder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

/**
 * 火箭轨道跃迁：玩家在星图中选择星球后，火箭连同玩家一起抵达目标维度地表。
 * <p>
 * 服务端会重新校验玩家是否真的坐在轨道状态的火箭里，避免改包客户端任意传送。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public class RocketTeleportHandler {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                RocketTeleportPacket.TYPE,
                RocketTeleportPacket.STREAM_CODEC,
                RocketTeleportHandler::handle
        );
        registrar.playToServer(
                OpenRocketStoragePacket.TYPE,
                OpenRocketStoragePacket.STREAM_CODEC,
                OpenRocketStoragePacket::handle
        );
        registrar.playToServer(
                RocketAssemblePacket.TYPE,
                RocketAssemblePacket.STREAM_CODEC,
                RocketAssemblePacket::handle
        );
        registrar.playToServer(
                RocketDriftRequestPacket.TYPE,
                RocketDriftRequestPacket.STREAM_CODEC,
                RocketTeleportHandler::handleDrift
        );
    }

    private static void handle(RocketTeleportPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.getVehicle() instanceof RocketEntity rocket)) {
                return;
            }
            if (rocket.getState() != RocketEntity.STATE_ORBIT) {
                player.displayClientMessage(
                        Component.translatable("message.newgc.rocket.no_orbit"), true);
                return;
            }

            ResourceKey<Level> targetKey = packet.dimension();
            if (!isAllowedDimension(targetKey)) {
                return;
            }
            // 按当前等级和所在天体强制校验，客户端星图只是同一规则的展示。
            int tier = rocket.getTier();
            if (!RocketDestinations.canReach(targetKey, player.level().dimension(), tier)) {
                boolean hasTarget = RocketDestinations.hasAnyTarget(
                        player.level().dimension(), tier);
                if (!hasTarget) {
                    player.displayClientMessage(
                            Component.translatable("message.newgc.rocket.no_targets",
                                    RocketEntity.NO_TARGET_GRACE_TICKS / 20), true);
                } else {
                    player.displayClientMessage(Component.translatable(
                            "message.newgc.rocket.out_of_range",
                            RocketDestinations.nameComponent(targetKey),
                            Component.translatable(RocketDestinations.tierNameKey(tier)),
                            RocketDestinations.targetSummaryComponent(
                                    player.level().dimension(), tier)), true);
                }
                return;
            }
            ServerLevel targetLevel = player.server.getLevel(targetKey);
            if (targetLevel == null) {
                return;
            }
            ServerLevel sourceLevel = (ServerLevel) player.level();

            int x = Mth.floor(player.getX());
            int z = Mth.floor(player.getZ());
            // 必须落在陆地：液体表面（水、岩浆、酸雨）以及液体上方都会被跳过；
            // 首选列没有陆地时，向周围 32 格寻找最近的安全陆地。
            BlockPos landing = LandingSpotFinder.findLanding(
                    targetLevel, x, z, RocketEntity.LANDING_CLEARANCE);
            if (landing == null) {
                player.displayClientMessage(Component.translatable(
                        "message.newgc.landing.no_land"), true);
                return;
            }

            // 先备份储物舱，再销毁旧火箭
            NonNullList<ItemStack> contents = NonNullList.withSize(
                    RocketEntity.CARGO_SIZE, ItemStack.EMPTY);
            for (int i = 0; i < contents.size(); i++) {
                contents.set(i, rocket.getCargo().getItem(i).copy());
            }
            ItemStack fuelItem = rocket.getFuelTank().getItem(0).copy();

            player.stopRiding();
            rocket.discard();

            // 清除源星球里没有乘客、仍停留在上升、轨道或漂流状态的遗留火箭，
            // 避免完成跃迁后旧星球天空中还挂着一枚火箭实体。
            // 目标星球不清理，避免误删其他玩家停靠在轨道上的火箭。
            discardOrphanedRockets(sourceLevel, rocket.getUUID());

            double landingY = landing.getY();
            player.teleportTo(targetLevel,
                    landing.getX() + 0.5D, landingY, landing.getZ() + 0.5D,
                    player.getYRot(), player.getXRot());

            RocketEntity arrival = ModEntities.ROCKET.get().create(targetLevel);
            if (arrival == null) {
                return;
            }
            arrival.moveTo(landing.getX() + 0.5D, landingY, landing.getZ() + 0.5D,
                    player.getYRot(), 0.0F);
            arrival.setTier(rocket.getTier());
            for (int i = 0; i < contents.size(); i++) {
                arrival.getCargo().setItem(i, contents.get(i));
            }
            arrival.getFuelTank().setItem(0, fuelItem);
            targetLevel.addFreshEntity(arrival);
            player.startRiding(arrival, true);

            player.displayClientMessage(Component.translatable(
                    "message.newgc.rocket.arrived",
                    targetKey.location().getPath()), false);
        });
    }

    /** 玩家在没有可用目的地时主动关闭星图：立即请求漂流。 */
    private static void handleDrift(RocketDriftRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.getVehicle() instanceof RocketEntity rocket)
                    || rocket.getState() != RocketEntity.STATE_ORBIT) {
                return;
            }
            if (!rocket.beginDrift()) {
                player.displayClientMessage(
                        Component.translatable("message.newgc.rocket.drift_blocked"), true);
            }
        });
    }

    private static boolean isAllowedDimension(ResourceKey<Level> key) {
        return key.equals(Level.OVERWORLD) || ModDimensions.ALL_LEVEL_KEYS.contains(key);
    }

    /**
     * 清除关卡中遗留的无乘客飞行火箭。
     * <p>
     * 只处理上升、轨道、漂流三种状态；地面停靠（IDLE）的火箭和正在载人的
     * 火箭不会被误删。完成跃迁时调用一次，确保旧星球不会留下悬空火箭。
     */
    private static void discardOrphanedRockets(ServerLevel level, @Nullable java.util.UUID keepId) {
        java.util.List<RocketEntity> stale = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (!(entity instanceof RocketEntity rocket)) {
                continue;
            }
            if (keepId != null && keepId.equals(rocket.getUUID())) {
                continue;
            }
            if (!rocket.getPassengers().isEmpty()) {
                continue;
            }
            int state = rocket.getState();
            boolean airborneState = state == RocketEntity.STATE_ASCENT
                    || state == RocketEntity.STATE_ORBIT
                    || state == RocketEntity.STATE_DRIFT;
            // 即使状态因存档/异常变成 IDLE，建筑高度以上的无乘客火箭也应清掉。
            boolean stuckAboveWorld = rocket.getY() > level.getMaxBuildHeight() + 32.0D;
            if (airborneState || stuckAboveWorld) {
                stale.add(rocket);
            }
        }
        for (RocketEntity rocket : stale) {
            rocket.discard();
        }
    }

}
