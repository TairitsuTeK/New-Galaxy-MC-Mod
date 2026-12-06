package com.tairitsutek.newgc.Planets.gasgiant.server;

import com.tairitsutek.newgc.NewGalaxyMain;
import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.Planets.gasgiant.network.GasGiantStormPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 天王星 / 海王星的风暴状态机。
 * <p>
 * 逻辑与木星/土星风暴一致（平静 → 增强 → 峰值 → 暴烈 → 衰减），
 * 但两颗冰巨星共用同一套代码，只是持续时间不同：
 * <ul>
 *     <li>天王星：风暴较少、周期更长，强度上限略低；</li>
 *     <li>海王星：太阳系风速之最，暴烈阶段更频繁、持续更久。</li>
 * </ul>
 * 服务端每 10 tick 同步一次状态，客户端只负责渲染粒子。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public final class GasGiantStormManager {

    public enum Planet {
        URANUS, NEPTUNE
    }

    public enum Phase {
        CALM, RISING, PEAK, SUDDEN, FALLING
    }

    /** 客户端粒子按这个上限归一化。 */
    public static final float MAX_STRENGTH = 2.5F;
    /** PEAK 阶段理论上限。 */
    public static final float PEAK_REFERENCE = 1.5F;

    private static final float CALM_MIN = 0.0F, CALM_MAX = 0.15F;
    private static final float RISING_MIN = 0.2F, RISING_MAX = 0.7F;
    private static final float PEAK_MIN = 1.0F, PEAK_MAX = 1.5F;
    private static final float SUDDEN_MIN = 2.0F, SUDDEN_MAX = 3.0F;
    private static final float FALLING_MIN = 0.3F, FALLING_MAX = 0.8F;

    private static final float SMOOTH = 0.20F;
    private static final float PHASE_SNAP = 0.7F;
    private static final int BASE_TARGET_REROLL_INTERVAL = 100;
    private static final float WAVE_AMPLITUDE = 0.1F;
    private static final float WAVE_PERIOD = 0.01F;

    private static final int SYNC_INTERVAL = 10;

    private static final RandomSource RNG = RandomSource.create();

    private static final Simulation URANUS = new Simulation(
            400, 800, 240, 480, 320, 640, 600, 1200, 300, 600);
    private static final Simulation NEPTUNE = new Simulation(
            300, 600, 200, 400, 360, 720, 800, 1400, 300, 600);

    private GasGiantStormManager() {
    }

    /** 服务端读取当前强度。 */
    public static float getStrength(Planet planet) {
        return simulation(planet).stormStrength;
    }

    public static Phase getPhase(Planet planet) {
        return simulation(planet).phase;
    }

    private static Simulation simulation(Planet planet) {
        return planet == Planet.NEPTUNE ? NEPTUNE : URANUS;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel uranus = null;
        ServerLevel neptune = null;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.dimension().equals(ModDimensions.URANUS_LEVEL_KEY)) {
                uranus = level;
            } else if (level.dimension().equals(ModDimensions.NEPTUNE_LEVEL_KEY)) {
                neptune = level;
            }
        }

        tickPlanet(Planet.URANUS, URANUS, uranus);
        tickPlanet(Planet.NEPTUNE, NEPTUNE, neptune);
    }

    private static void tickPlanet(Planet planet, Simulation sim, ServerLevel level) {
        if (level == null) {
            sim.reset();
            return;
        }

        sim.tick(RNG);

        if (++sim.syncCounter < SYNC_INTERVAL) {
            return;
        }
        sim.syncCounter = 0;

        GasGiantStormPayload payload = new GasGiantStormPayload(
                planet.ordinal(),
                sim.phase.ordinal(),
                sim.phaseTimer,
                sim.stormStrength);
        for (ServerPlayer player : level.players()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /**
     * 单个星球的风暴模拟状态。
     */
    private static final class Simulation {

        private final int calmMinTicks, calmMaxTicks;
        private final int risingMinTicks, risingMaxTicks;
        private final int peakMinTicks, peakMaxTicks;
        private final int suddenMinTicks, suddenMaxTicks;
        private final int fallingMinTicks, fallingMaxTicks;

        private Phase phase = Phase.CALM;
        private int phaseTimer;
        private int globalTick;
        private float baseTarget = CALM_MIN;
        private float targetStrength = CALM_MIN;
        private float stormStrength = CALM_MIN;
        private int syncCounter;
        private boolean initialized;

        private Simulation(int calmMinTicks, int calmMaxTicks,
                           int risingMinTicks, int risingMaxTicks,
                           int peakMinTicks, int peakMaxTicks,
                           int suddenMinTicks, int suddenMaxTicks,
                           int fallingMinTicks, int fallingMaxTicks) {
            this.calmMinTicks = calmMinTicks;
            this.calmMaxTicks = calmMaxTicks;
            this.risingMinTicks = risingMinTicks;
            this.risingMaxTicks = risingMaxTicks;
            this.peakMinTicks = peakMinTicks;
            this.peakMaxTicks = peakMaxTicks;
            this.suddenMinTicks = suddenMinTicks;
            this.suddenMaxTicks = suddenMaxTicks;
            this.fallingMinTicks = fallingMinTicks;
            this.fallingMaxTicks = fallingMaxTicks;
        }

        private void reset() {
            phase = Phase.CALM;
            phaseTimer = 0;
            globalTick = 0;
            baseTarget = CALM_MIN;
            targetStrength = CALM_MIN;
            stormStrength = CALM_MIN;
            syncCounter = 0;
            initialized = false;
        }

        private void tick(RandomSource rng) {
            if (!initialized) {
                // 每次来到这颗星球都从真正的平静期开始。
                phase = Phase.CALM;
                phaseTimer = randomDuration(rng, Phase.CALM);
                baseTarget = CALM_MIN;
                targetStrength = CALM_MIN;
                stormStrength = CALM_MIN;
                initialized = true;
            }

            globalTick++;

            phaseTimer--;
            if (phaseTimer <= 0) {
                switchToNextPhase(rng);
                baseTarget = randomStrength(rng, phase);
                stormStrength += (baseTarget - stormStrength) * PHASE_SNAP;
            } else if (globalTick % BASE_TARGET_REROLL_INTERVAL == 0) {
                baseTarget = randomStrength(rng, phase);
            }

            float wave = (float) Math.sin(globalTick * WAVE_PERIOD) * WAVE_AMPLITUDE;
            targetStrength = baseTarget + wave;
            stormStrength += (targetStrength - stormStrength) * SMOOTH;

            if (Float.isNaN(stormStrength) || Float.isInfinite(stormStrength)) {
                stormStrength = CALM_MIN;
            }
            stormStrength = Math.max(0.0F, Math.min(MAX_STRENGTH, stormStrength));
        }

        private void switchToNextPhase(RandomSource rng) {
            Phase next;
            switch (phase) {
                case CALM -> {
                    float r = rng.nextFloat();
                    if (r < 0.40F) {
                        next = Phase.SUDDEN;
                    } else if (r < 0.90F) {
                        next = Phase.RISING;
                    } else {
                        next = Phase.PEAK;
                    }
                }
                case RISING -> next = rng.nextFloat() < 0.90F ? Phase.PEAK : Phase.SUDDEN;
                case PEAK -> next = rng.nextFloat() < 0.70F ? Phase.SUDDEN : Phase.FALLING;
                case SUDDEN -> next = rng.nextFloat() < 0.40F ? Phase.PEAK : Phase.FALLING;
                case FALLING -> next = Phase.CALM;
                default -> next = Phase.CALM;
            }
            phase = next;
            phaseTimer = randomDuration(rng, next);
        }

        private float randomStrength(RandomSource rng, Phase target) {
            return switch (target) {
                case CALM -> lerp(CALM_MIN, CALM_MAX, rng.nextFloat());
                case RISING -> lerp(RISING_MIN, RISING_MAX, rng.nextFloat());
                case PEAK -> lerp(PEAK_MIN, PEAK_MAX, rng.nextFloat());
                case SUDDEN -> lerp(SUDDEN_MIN, SUDDEN_MAX, rng.nextFloat());
                case FALLING -> lerp(FALLING_MIN, FALLING_MAX, rng.nextFloat());
            };
        }

        private int randomDuration(RandomSource rng, Phase target) {
            return switch (target) {
                case CALM -> calmMinTicks + rng.nextInt(calmMaxTicks - calmMinTicks + 1);
                case RISING -> risingMinTicks + rng.nextInt(risingMaxTicks - risingMinTicks + 1);
                case PEAK -> peakMinTicks + rng.nextInt(peakMaxTicks - peakMinTicks + 1);
                case SUDDEN -> suddenMinTicks + rng.nextInt(suddenMaxTicks - suddenMinTicks + 1);
                case FALLING -> fallingMinTicks + rng.nextInt(fallingMaxTicks - fallingMinTicks + 1);
            };
        }

        private static float lerp(float a, float b, float t) {
            return a + (b - a) * t;
        }
    }
}
