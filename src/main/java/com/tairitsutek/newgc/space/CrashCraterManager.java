package com.tairitsutek.newgc.space;

import com.tairitsutek.newgc.NewGalaxyMain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * 火箭坠毁弹坑的分帧清理器。
 * <p>
 * 40 点威力的原版爆炸如果在单 tick 内破坏地形，会产生上百万次方块射线检测
 * 和数千次方块更新，表现为“坠地后卡一下才爆炸”。
 * <p>
 * 因此坠毁时只执行一次不破坏方块的爆炸（实体伤害/击退/音效/粒子仍然正常），
 * 弹坑交给这里每 tick 处理固定数量的方块，避免主线程卡顿。
 */
@EventBusSubscriber(modid = NewGalaxyMain.MODID)
public final class CrashCraterManager {

    /** 每 tick 最多销毁的方块数，兼顾弹坑成型速度与服务器帧率。 */
    private static final int BLOCKS_PER_TICK = 384;
    /** 坠毁弹坑半径（格）。 */
    public static final int CRATER_RADIUS = 10;
    /** 抗爆性高于该值的方块保留（黑曜石、基岩等）。 */
    private static final float MAX_BLAST_RESISTANCE = 100.0F;

    private static final Deque<Task> TASKS = new ArrayDeque<>();

    private CrashCraterManager() {
    }

    private static final class Task {
        private final ServerLevel level;
        private final Iterator<BlockPos> positions;

        private Task(ServerLevel level, Iterator<BlockPos> positions) {
            this.level = level;
            this.positions = positions;
        }
    }

    /**
     * 在指定位置排队生成一个球形弹坑。
     */
    public static void enqueue(ServerLevel level, double x, double y, double z, int radius) {
        int centerX = Mth.floor(x);
        int centerY = Mth.floor(y);
        int centerZ = Mth.floor(z);
        int radiusSq = radius * radius;

        List<BlockPos> positions = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radiusSq) {
                        continue;
                    }
                    positions.add(new BlockPos(centerX + dx, centerY + dy, centerZ + dz));
                }
            }
        }

        TASKS.addLast(new Task(level, positions.iterator()));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (TASKS.isEmpty()) {
            return;
        }

        Iterator<Task> tasks = TASKS.iterator();
        while (tasks.hasNext()) {
            Task task = tasks.next();
            int budget = BLOCKS_PER_TICK;

            while (budget-- > 0 && task.positions.hasNext()) {
                BlockPos pos = task.positions.next();
                if (!task.level.isLoaded(pos)) {
                    continue;
                }

                BlockState state = task.level.getBlockState(pos);
                if (state.isAir()) {
                    continue;
                }
                if (state.getBlock().getExplosionResistance() > MAX_BLAST_RESISTANCE) {
                    continue;
                }

                // 不掉落物品：避免一次坠毁生成上千个 ItemEntity。
                task.level.destroyBlock(pos, false);
            }

            if (!task.positions.hasNext()) {
                tasks.remove();
            }
        }
    }
}
