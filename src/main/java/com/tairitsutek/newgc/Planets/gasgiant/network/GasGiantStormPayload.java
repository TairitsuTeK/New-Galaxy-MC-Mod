package com.tairitsutek.newgc.Planets.gasgiant.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.gasgiant.client.GasGiantStormClientCache;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 冰巨星（天王星/海王星）风暴状态同步。
 * <p>
 * {@code planetOrdinal}：0 = 天王星，1 = 海王星。
 */
public record GasGiantStormPayload(
        int planetOrdinal,
        int phaseOrdinal,
        int phaseTimer,
        float stormStrength
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<GasGiantStormPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(NewGalaxyMain.MODID, "gas_giant_storm"));

    public static final StreamCodec<ByteBuf, GasGiantStormPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, GasGiantStormPayload::planetOrdinal,
                    ByteBufCodecs.VAR_INT, GasGiantStormPayload::phaseOrdinal,
                    ByteBufCodecs.VAR_INT, GasGiantStormPayload::phaseTimer,
                    ByteBufCodecs.FLOAT, GasGiantStormPayload::stormStrength,
                    GasGiantStormPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GasGiantStormPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GasGiantStormClientCache.set(
                payload.planetOrdinal(),
                payload.phaseOrdinal(),
                payload.phaseTimer(),
                payload.stormStrength()
        ));
    }
}
