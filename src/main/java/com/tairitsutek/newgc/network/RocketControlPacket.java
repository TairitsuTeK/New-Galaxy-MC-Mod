package com.tairitsutek.newgc.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.entity.RocketEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/**
 * C2S：玩家在火箭内使用 WASD/QE 控制俯仰、偏航和翻滚。
 * <p>
 * mask 的位定义见 {@link RocketEntity#CONTROL_FORWARD} 等常量。
 */
public record RocketControlPacket(int mask) implements CustomPacketPayload {

    public static final Type<RocketControlPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    NewGalaxyMain.MODID, "rocket_control"));

    public static final StreamCodec<ByteBuf, RocketControlPacket> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(RocketControlPacket::new, RocketControlPacket::mask);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RocketControlPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.getVehicle() instanceof RocketEntity rocket) {
                rocket.handleControlInput(packet.mask());
            }
        });
    }
}
