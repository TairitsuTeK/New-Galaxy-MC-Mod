package com.tairitsutek.newgc.Planets.neptune.client;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.Planets.gasgiant.client.GasGiantStormClientCache;
import com.tairitsutek.newgc.client.HighAltitudeSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 海王星风暴粒子。
 * <p>
 * 海王星拥有太阳系最快的风（约 2,100 km/h），大气中的甲烷让它呈现
 * 深邃的蓝色，高层则常有白色甲烷卷云。这里用高速的深蓝色/蓝色尘粒
 * 表现风带，并在高强度时加入白色冰晶与云团，模拟“大暗斑”风暴边缘
 * 被撕扯出的白色云带。
 * <p>
 * 性能：粒子参数全部预构造，每 2 tick 生成一次，并限制最大数量。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class NeptuneStormParticles {

    private static final RandomSource RNG = RandomSource.create();

    private static final float THRESHOLD = 0.30F;

    private static final int RADIUS = 24;
    private static final int HEIGHT_MIN = -2;
    private static final int HEIGHT_MAX = 16;

    private static final int BASE_COUNT = 6;
    private static final int MAX_COUNT = 34;

    private static final double BASE_SPEED = 3.2D;
    private static final double MAX_SPEED = 9.0D;

    private static final float WIND_ANGLE = (float) Math.toRadians(205.0F);
    private static final double JITTER = 0.20D;
    private static final double VERTICAL_DRIFT = 0.025D;

    private static final int TICK_INTERVAL = 2;

    private static final BlockParticleOption BLUE_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.BLUE_CONCRETE.defaultBlockState());
    private static final BlockParticleOption LIGHT_BLUE_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
    private static final BlockParticleOption WHITE_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.WHITE_CONCRETE.defaultBlockState());

    private NeptuneStormParticles() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) return;
        if (!player.level().dimension().equals(ModDimensions.NEPTUNE_LEVEL_KEY)) return;
        if (!(player.level() instanceof ClientLevel level)) return;
        if (HighAltitudeSky.shouldStopPlanetAmbientParticles()) return;
        if (level.getGameTime() % TICK_INTERVAL != 0) return;

        spawn(level, player);
    }

    private static void spawn(ClientLevel level, Player player) {
        float strength = GasGiantStormClientCache.getStrength(GasGiantStormClientCache.NEPTUNE);
        if (strength < THRESHOLD) return;

        float t = (strength - THRESHOLD) / (2.5F - THRESHOLD);
        t = Math.max(0.0F, Math.min(1.0F, t));

        int count = (int) (BASE_COUNT + (MAX_COUNT - BASE_COUNT) * t);
        double speed = BASE_SPEED + (MAX_SPEED - BASE_SPEED) * t;

        double dirX = Math.cos(WIND_ANGLE);
        double dirZ = Math.sin(WIND_ANGLE);

        for (int i = 0; i < count; i++) {
            double px = player.getX() + (RNG.nextDouble() - 0.5D) * RADIUS * 2.0D;
            double pz = player.getZ() + (RNG.nextDouble() - 0.5D) * RADIUS * 2.0D;
            double py = player.getY() + HEIGHT_MIN
                    + RNG.nextDouble() * (HEIGHT_MAX - HEIGHT_MIN);

            if (!level.isEmptyBlock(BlockPos.containing(px, py, pz))) continue;

            double vx = dirX * speed * (0.75D + RNG.nextDouble() * 0.5D)
                    + (RNG.nextDouble() - 0.5D) * JITTER * speed;
            double vz = dirZ * speed * (0.75D + RNG.nextDouble() * 0.5D)
                    + (RNG.nextDouble() - 0.5D) * JITTER * speed;
            double vy = (RNG.nextDouble() - 0.5D) * VERTICAL_DRIFT;

            float roll = RNG.nextFloat();
            if (roll < 0.45F) {
                level.addParticle(BLUE_DUST, px, py, pz, vx, vy, vz);
            } else if (roll < 0.78F) {
                level.addParticle(LIGHT_BLUE_DUST, px, py, pz, vx, vy, vz);
            } else {
                level.addParticle(WHITE_DUST, px, py, pz, vx, vy, vz);
            }

            if (t > 0.5F) {
                // 高层白色甲烷卷云：模拟大暗斑边缘的亮白云带。
                if (RNG.nextFloat() < 0.12F * t) {
                    level.addParticle(ParticleTypes.SNOWFLAKE,
                            px, py + 2.0D, pz, vx * 0.8D, 0.02D, vz * 0.8D);
                }
                if (RNG.nextFloat() < 0.06F * t) {
                    level.addParticle(ParticleTypes.CLOUD,
                            px, py + 4.0D, pz, vx * 0.6D, 0.01D, vz * 0.6D);
                }
            }
        }
    }
}
