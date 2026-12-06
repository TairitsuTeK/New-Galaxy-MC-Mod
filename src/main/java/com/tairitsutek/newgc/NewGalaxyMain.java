package com.tairitsutek.newgc;

import com.mojang.logging.LogUtils;
import com.tairitsutek.newgc.Moons.io.network.IoQuakeDebugPayload; // ★ 补充的 Import
import com.tairitsutek.newgc.Moons.io.network.IoQuakePayload;
import com.tairitsutek.newgc.Moons.io.network.IoVolcanoDebugPayload;
import com.tairitsutek.newgc.Moons.io.network.IoVolcanoPayload;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.Planets.gasgiant.network.GasGiantStormPayload;
import com.tairitsutek.newgc.Planets.jupiter.network.JupiterStormPayload;
import com.tairitsutek.newgc.Planets.saturn.network.SaturnStormPayload;
import com.tairitsutek.newgc.Planets.mars.network.MarsDustStormPayload;
import com.tairitsutek.newgc.Planets.mars.network.MarsVolcanoDebugPayload;
import com.tairitsutek.newgc.Planets.mars.network.MarsVolcanoPayload;
import com.tairitsutek.newgc.Planets.mercury.network.MercurySolarFlarePayload;
import com.tairitsutek.newgc.block.PlanetsBlock;
import com.tairitsutek.newgc.block.entity.ModBlockEntities;
import com.tairitsutek.newgc.config.NewGalaxyConfig;
import com.tairitsutek.newgc.item.material.Material;
import com.tairitsutek.newgc.block.MachinesBlock;
import com.tairitsutek.newgc.entity.ModEntities;
import com.tairitsutek.newgc.menu.ModMenus;
import com.tairitsutek.newgc.network.RocketLaunchPacket;
import com.tairitsutek.newgc.network.RocketOrbitPacket;
import com.tairitsutek.newgc.network.RocketControlPacket;
import com.tairitsutek.newgc.network.OpenGearPacket;
import com.tairitsutek.newgc.network.CloseGearPacket;
import com.tairitsutek.newgc.event.oxygen.ModAttachments;
import com.tairitsutek.newgc.event.oxygen.OxygenSyncPacket;
import com.tairitsutek.newgc.item.ToolsItem;
import com.tairitsutek.newgc.item.WearablesItem;
import com.tairitsutek.newgc.particle.ModParticleTypes;
import com.tairitsutek.newgc.recipe.ModRecipes;
import com.tairitsutek.newgc.sound.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

@Mod(NewGalaxyMain.MODID)
public class NewGalaxyMain {
    public static final String MODID = "newgc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public NewGalaxyMain(IEventBus modEventBus, ModContainer modContainer) {
        PlanetsBlock.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ToolsItem.register(modEventBus);
        WearablesItem.register(modEventBus);
        com.tairitsutek.newgc.fluid.ModFluids.register(modEventBus);
        ModAttachments.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);

        modContainer.registerConfig(ModConfig.Type.CLIENT, NewGalaxyConfig.SPEC);

        ModDimensions.register();
        MachinesBlock.register(modEventBus);
        Material.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModSounds.register(modEventBus);
        ModEntities.register(modEventBus);
        ModParticleTypes.register(modEventBus);
    }

    private void registerPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");

        // ========== S2C ==========
        registrar.playToClient(
                OxygenSyncPacket.TYPE,
                OxygenSyncPacket.STREAM_CODEC,
                OxygenSyncPacket::handle
        );
        registrar.playToClient(
                JupiterStormPayload.TYPE,
                JupiterStormPayload.STREAM_CODEC,
                JupiterStormPayload::handle
        );
        registrar.playToClient(
                SaturnStormPayload.TYPE,
                SaturnStormPayload.STREAM_CODEC,
                SaturnStormPayload::handle
        );
        registrar.playToClient(
                GasGiantStormPayload.TYPE,
                GasGiantStormPayload.STREAM_CODEC,
                GasGiantStormPayload::handle
        );
        registrar.playToClient(
                MarsVolcanoPayload.TYPE,
                MarsVolcanoPayload.STREAM_CODEC,
                MarsVolcanoPayload::handle
        );
        registrar.playToClient(
                MarsDustStormPayload.TYPE,
                MarsDustStormPayload.STREAM_CODEC,
                MarsDustStormPayload::handle
        );
        registrar.playToClient(
                MercurySolarFlarePayload.TYPE,
                MercurySolarFlarePayload.STREAM_CODEC,
                MercurySolarFlarePayload::handle
        );
        registrar.playToClient(
                IoQuakePayload.TYPE,
                IoQuakePayload.STREAM_CODEC,
                IoQuakePayload::handle
        );
        registrar.playToClient(
                IoVolcanoPayload.TYPE,
                IoVolcanoPayload.STREAM_CODEC,
                IoVolcanoPayload::handle
        );
        registrar.playToClient(
                RocketOrbitPacket.TYPE,
                RocketOrbitPacket.STREAM_CODEC,
                RocketOrbitPacket::handle
        );

        // ========== C2S ==========
        registrar.playToServer(
                RocketLaunchPacket.TYPE,
                RocketLaunchPacket.STREAM_CODEC,
                RocketLaunchPacket::handle
        );
        registrar.playToServer(
                RocketControlPacket.TYPE,
                RocketControlPacket.STREAM_CODEC,
                RocketControlPacket::handle
        );
        registrar.playToServer(
                OpenGearPacket.TYPE,
                OpenGearPacket.STREAM_CODEC,
                OpenGearPacket::handle
        );
        registrar.playToServer(
                CloseGearPacket.TYPE,
                CloseGearPacket.STREAM_CODEC,
                CloseGearPacket::handle
        );
        registrar.playToServer(
                MarsVolcanoDebugPayload.TYPE,
                MarsVolcanoDebugPayload.STREAM_CODEC,
                MarsVolcanoDebugPayload::handle
        );

        // ★ 补充：木卫一地震调试包注册
        registrar.playToServer(
                IoQuakeDebugPayload.TYPE,
                IoQuakeDebugPayload.STREAM_CODEC,
                IoQuakeDebugPayload::handle
        );

        registrar.playToServer(
                IoVolcanoDebugPayload.TYPE,
                IoVolcanoDebugPayload.STREAM_CODEC,
                IoVolcanoDebugPayload::handle
        );
    }

}