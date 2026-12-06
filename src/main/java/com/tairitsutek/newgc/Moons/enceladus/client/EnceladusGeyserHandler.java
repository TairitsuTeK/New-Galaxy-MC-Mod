package com.tairitsutek.newgc.Moons.enceladus.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.client.HighAltitudeSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 土卫二表面的冰火山/间歇泉。
 * <p>
 * 从冰面向上喷出白色水汽与甲烷羽流，并夹杂冰晶。只在土卫二维度、
 * 玩家仍处于近地面时生成；离开大气层后停止，避免在高空凭空冒烟。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class EnceladusGeyserHandler {

    private static final RandomSource RNG = RandomSource.create();
    private static final int TICK_INTERVAL = 45;
    private static final int MIN_RADIUS = 8;
    private static final int MAX_RADIUS = 30;

    private EnceladusGeyserHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) return;
        if (!player.level().dimension().equals(ModDimensions.ENCELADUS_LEVEL_KEY)) return;
        if (!(player.level() instanceof ClientLevel level)) return;
        if (HighAltitudeSky.shouldStopPlanetAmbientParticles()) return;
        if (player.tickCount % TICK_INTERVAL != 0) return;

        spawnGeyser(level, player);
        if (RNG.nextFloat() < 0.25f) {
            spawnGeyser(level, player);
        }
    }

    private static void spawnGeyser(ClientLevel level, Player player) {
        double angle = RNG.nextDouble() * Math.PI * 2.0;
        double radius = MIN_RADIUS + RNG.nextDouble() * (MAX_RADIUS - MIN_RADIUS);
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * radius);
        int z = (int) Math.floor(player.getZ() + Math.sin(angle) * radius);
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos below = new BlockPos(x, surfaceY - 1, z);
        if (level.isEmptyBlock(below)) {
            return;
        }

        double baseX = x + 0.5;
        double baseZ = z + 0.5;
        double baseY = surfaceY + 0.15;

        // 底部冰雾环
        for (int i = 0; i < 10; i++) {
            double a = RNG.nextDouble() * Math.PI * 2.0;
            double speed = 0.03 + RNG.nextDouble() * 0.09;
            level.addParticle(ParticleTypes.CLOUD,
                    baseX + Math.cos(a) * 0.6,
                    baseY + RNG.nextDouble() * 0.5,
                    baseZ + Math.sin(a) * 0.6,
                    Math.cos(a) * speed,
                    0.04 + RNG.nextDouble() * 0.06,
                    Math.sin(a) * speed);
        }

        // 垂直水汽/甲烷羽流
        int height = 14 + RNG.nextInt(12);
        for (int i = 0; i < height; i++) {
            double y = baseY + i * 0.55;
            double spread = 0.12 + i * 0.018;
            double px = baseX + (RNG.nextDouble() - 0.5) * spread;
            double pz = baseZ + (RNG.nextDouble() - 0.5) * spread;

            double vx = (RNG.nextDouble() - 0.5) * 0.06;
            double vz = (RNG.nextDouble() - 0.5) * 0.06;
            double vy = 0.10 + RNG.nextDouble() * 0.10;

            level.addParticle(ParticleTypes.CLOUD, px, y, pz, vx, vy, vz);

            if (i % 3 == 0) {
                level.addParticle(ParticleTypes.SNOWFLAKE,
                        px + (RNG.nextDouble() - 0.5) * 0.35,
                        y,
                        pz + (RNG.nextDouble() - 0.5) * 0.35,
                        vx * 0.6, vy * 0.35, vz * 0.6);
            }
            if (i % 6 == 0) {
                level.addParticle(ParticleTypes.WHITE_ASH,
                        px, y, pz,
                        vx * 0.8, vy * 0.7, vz * 0.8);
            }
            if (i % 11 == 0) {
                level.addParticle(ParticleTypes.END_ROD,
                        px, y, pz,
                        vx * 0.5, vy * 0.9, vz * 0.5);
            }
        }
    }
}
