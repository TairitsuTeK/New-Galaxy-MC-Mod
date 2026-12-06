package com.tairitsutek.newgc.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** C2S：关闭银河装备栏，返回原版物品栏。 */
public record CloseGearPacket() implements CustomPacketPayload {

    public static final Type<CloseGearPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "close_gear"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CloseGearPacket> STREAM_CODEC =
            StreamCodec.unit(new CloseGearPacket());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CloseGearPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                player.closeContainer();
            }
        });
    }
}
