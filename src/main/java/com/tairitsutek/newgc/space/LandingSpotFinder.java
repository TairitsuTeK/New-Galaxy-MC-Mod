package com.tairitsutek.newgc.space;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * 天体传送的安全落点查找。
 *
 * <p>核心规则：落点下方必须是**非空气、非液体**的陆地方块；落点上方的
 * {@code clearance} 格必须全是空气。若目标列是酸湖、岩浆湖或海洋，则向
 * 外一圈圈搜索最近的安全陆地；整个搜索范围都没有陆地时返回 {@code null}，
 * 由调用方取消传送，而不是把玩家/火箭放进液体。</p>
 */
public final class LandingSpotFinder {

    /** 水平搜索最大半径（格）。 */
    private static final int MAX_SEARCH_RADIUS = 32;
    /** 单个竖直列的最大搜索高度。 */
    private static final int MAX_VERTICAL_SEARCH = 48;

    private LandingSpotFinder() {
    }

    /**
     * 在目标坐标附近寻找安全陆地落点。
     *
     * @param level     目标维度
     * @param x         首选 X
     * @param z         首选 Z
     * @param clearance 落点上方需要保留的空气格数
     * @return 安全落点；附近没有陆地时返回 null
     */
    @Nullable
    public static BlockPos findLanding(ServerLevel level, int x, int z, int clearance) {
        BlockPos direct = findInColumn(level, x, z, clearance);
        if (direct != null) {
            return direct;
        }

        // 以首选坐标为中心按方形环向外搜索。液体湖通常不大，
        // 32 格半径已经能覆盖酸湖/岩浆湖周边的陆地。
        for (int radius = 1; radius <= MAX_SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    BlockPos found = findInColumn(level, x + dx, z + dz, clearance);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos findInColumn(ServerLevel level, int x, int z, int clearance) {
        // 强制加载该列所在区块，避免未加载区块的 getHeight 返回最低高度。
        level.getChunk(x >> 4, z >> 4);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        int minY = level.getMinBuildHeight() + 1;
        int maxY = level.getMaxBuildHeight() - clearance - 1;
        int start = Mth.clamp(surface, minY, maxY);

        for (int y = start; y < start + MAX_VERTICAL_SEARCH && y <= maxY; y++) {
            if (!hasClearance(level, x, y, z, clearance)) {
                continue;
            }

            BlockPos groundPos = new BlockPos(x, y - 1, z);
            BlockState ground = level.getBlockState(groundPos);
            if (ground.isAir() || !ground.getFluidState().isEmpty()) {
                // 空气柱或液体（水/岩浆/酸雨）表面都不是陆地落点。
                continue;
            }
            return new BlockPos(x, y, z);
        }
        return null;
    }

    private static boolean hasClearance(ServerLevel level, int x, int y, int z, int clearance) {
        for (int dy = 0; dy < clearance; dy++) {
            if (!level.isEmptyBlock(new BlockPos(x, y + dy, z))) {
                return false;
            }
        }
        return true;
    }
}
