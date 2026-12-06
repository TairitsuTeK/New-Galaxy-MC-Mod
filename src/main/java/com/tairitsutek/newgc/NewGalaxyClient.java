package com.tairitsutek.newgc;

import com.tairitsutek.newgc.client.particle.LaunchFlameParticle;
import com.tairitsutek.newgc.client.particle.LaunchSmokeParticle;
import com.tairitsutek.newgc.particle.ModParticleTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public class NewGalaxyClient {

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticleTypes.LAUNCH_FLAME.get(), LaunchFlameParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(), LaunchFlameParticle.LaunchedProvider::new);
        event.registerSpriteSet(ModParticleTypes.LAUNCH_SMOKE.get(), LaunchSmokeParticle.Provider::new);
    }
}