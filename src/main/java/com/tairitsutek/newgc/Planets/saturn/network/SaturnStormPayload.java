package com.tairitsutek.newgc.Planets.saturn.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.saturn.client.SaturnStormClientCache;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SaturnStormPayload(
        int phaseOrdinal,
        int phaseTimer,
        float stormStrength
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SaturnStormPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "saturn_storm"));

    public static final StreamCodec<ByteBuf, SaturnStormPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, SaturnStormPayload::phaseOrdinal,
                    ByteBufCodecs.VAR_INT, SaturnStormPayload::phaseTimer,
                    ByteBufCodecs.FLOAT,   SaturnStormPayload::stormStrength,
                    SaturnStormPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SaturnStormPayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
                SaturnStormClientCache.set(
                        payload.phaseOrdinal(),
                        payload.phaseTimer(),
                        payload.stormStrength()
                )
        );
    }
}