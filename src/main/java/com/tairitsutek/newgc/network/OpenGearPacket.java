package com.tairitsutek.newgc.network;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.menu.GearMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** C2S：打开 12 格银河装备栏。 */
public record OpenGearPacket() implements CustomPacketPayload {

    public static final Type<OpenGearPacket> TYPE =
            new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    NewGalaxyMain.MODID, "open_gear"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGearPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenGearPacket());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenGearPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                player.openMenu(new MenuProvider() {
                    @Override
                    public Component getDisplayName() {
                        return Component.translatable("gui.newgc.gear");
                    }

                    @Override
                    public AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory,
                                                            net.minecraft.world.entity.player.Player p) {
                        return new GearMenu(id, inventory);
                    }
                });
            }
        });
    }
}
