package com.tairitsutek.newgc.Planets.uranus.client;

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
 * 天王星风暴粒子。
 * <p>
 * 现实中的天王星大气以甲烷为主，整体呈淡青色，风暴表现为高速的
 * 青白色甲烷云带和少量白色冰晶。这里用快速横向的淡蓝色/白色尘粒模拟
 * 风带，强度较高时额外加入白色雪花（冰晶）与云团，贴近真实观感。
 * <p>
 * 性能：粒子参数全部预构造，每 2 tick 生成一次，并限制最大数量。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID, value = Dist.CLIENT)
public final class UranusStormParticles {

    private static final RandomSource RNG = RandomSource.create();

    private static final float THRESHOLD = 0.35F;

    private static final int RADIUS = 22;
    private static final int HEIGHT_MIN = -2;
    private static final int HEIGHT_MAX = 14;

    private static final int BASE_COUNT = 6;
    private static final int MAX_COUNT = 28;

    private static final double BASE_SPEED = 2.6D;
    private static final double MAX_SPEED = 7.0D;

    /** 天王星的自转轴几乎躺倒，风暴带方向与其它行星不同。 */
    private static final float WIND_ANGLE = (float) Math.toRadians(70.0F);
    private static final double JITTER = 0.18D;
    private static final double VERTICAL_DRIFT = 0.02D;

    private static final int TICK_INTERVAL = 2;

    private static final BlockParticleOption LIGHT_BLUE_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
    private static final BlockParticleOption CYAN_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.CYAN_CONCRETE.defaultBlockState());
    private static final BlockParticleOption WHITE_DUST =
            new BlockParticleOption(ParticleTypes.FALLING_DUST,
                    Blocks.WHITE_CONCRETE.defaultBlockState());

    private UranusStormParticles() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) return;
        if (!player.level().dimension().equals(ModDimensions.URANUS_LEVEL_KEY)) return;
        if (!(player.level() instanceof ClientLevel level)) return;
        // 已进入高空/太空后不再生成星球环境粒子。
        if (HighAltitudeSky.shouldStopPlanetAmbientParticles()) return;
        if (level.getGameTime() % TICK_INTERVAL != 0) return;

        spawn(level, player);
    }

    private static void spawn(ClientLevel level, Player player) {
        float strength = GasGiantStormClientCache.getStrength(GasGiantStormClientCache.URANUS);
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
            if (roll < 0.55F) {
                level.addParticle(LIGHT_BLUE_DUST, px, py, pz, vx, vy, vz);
            } else if (roll < 0.82F) {
                level.addParticle(WHITE_DUST, px, py, pz, vx, vy, vz);
            } else {
                level.addParticle(CYAN_DUST, px, py, pz, vx, vy, vz);
            }

            if (t > 0.55F) {
                // 高层白色甲烷云：稀疏、但很亮。
                if (RNG.nextFloat() < 0.10F * t) {
                    level.addParticle(ParticleTypes.SNOWFLAKE,
                            px, py + 2.0D, pz, vx * 0.8D, 0.02D, vz * 0.8D);
                }
                if (RNG.nextFloat() < 0.05F * t) {
                    level.addParticle(ParticleTypes.CLOUD,
                            px, py + 4.0D, pz, vx * 0.6D, 0.01D, vz * 0.6D);
                }
            }
        }
    }
}
