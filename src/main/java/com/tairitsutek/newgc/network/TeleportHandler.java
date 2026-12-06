package com.tairitsutek.newgc.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.item.ToolsItem;
import com.tairitsutek.newgc.space.LandingSpotFinder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public class TeleportHandler {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                TeleportRequestPacket.TYPE,
                TeleportRequestPacket.STREAM_CODEC,
                TeleportHandler::handle
        );
    }

    private static void handle(TeleportRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            // 服务端复核：防止改包客户端在没有传送器时任意传送。
            if (!player.getMainHandItem().is(ToolsItem.TELEPORTER.get())
                    && !player.getOffhandItem().is(ToolsItem.TELEPORTER.get())) {
                return;
            }

            ResourceKey<Level> targetKey = packet.dimension();
            if (!isAllowedDimension(targetKey)) return;

            ServerLevel targetLevel = player.server.getLevel(targetKey);
            if (targetLevel == null) return;
            if (player.level().dimension().equals(targetKey)) return;

            // 忽略客户端传来的 Y/坐标，使用当前 X/Z + 目标维度地表重新计算安全落点。
            int x = Mth.floor(player.getX());
            int z = Mth.floor(player.getZ());

            // 与火箭传送共用陆地落点规则：跳过水面、岩浆和酸雨，
            // 首选位置是液体时向周围搜索最近的干燥陆地。
            BlockPos safePos = LandingSpotFinder.findLanding(targetLevel, x, z, 2);
            if (safePos == null) {
                player.displayClientMessage(Component.translatable(
                        "message.newgc.landing.no_land"), true);
                return;
            }

            player.changeDimension(new DimensionTransition(
                    targetLevel,
                    Vec3.atBottomCenterOf(safePos),
                    Vec3.ZERO,
                    player.getYRot(),
                    player.getXRot(),
                    DimensionTransition.DO_NOTHING
            ));
        });
    }

    private static boolean isAllowedDimension(ResourceKey<Level> key) {
        return key.equals(Level.OVERWORLD) || ModDimensions.ALL_LEVEL_KEYS.contains(key);
    }
}