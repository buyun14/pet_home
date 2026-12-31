package com.github.yzqdev.pethome.recall;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** 只在目标维度已加载的空间落脚。找不到安全点时绝不回退到墙内、屋顶或虚空。 */
public final class SafePetPlacement {
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};
    private SafePetPlacement() {}

    @Nullable
    public static Vec3 find(ServerLevel level, Entity entity, BlockPos center) {
        // 由近到远按方环搜索，最多检查 11 × 11 列，避免向世界底部扫描。
        for (int r = 0; r <= 5; r++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                    for (int dy : HEIGHTS) {
                        BlockPos pos = center.offset(x, dy, z);
                        if (safe(level, entity, pos)) return Vec3.atBottomCenterOf(pos);
                    }
                }
            }
        }
        return null;
    }

    public static boolean safe(ServerLevel level, Entity entity, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) return false;
        boolean aquatic = entity.getType() == EntityTypes.AXOLOTL || entity.getType() == EntityTypes.NAUTILUS
                || entity.getType() == EntityTypes.ZOMBIE_NAUTILUS;
        BlockPos floor = pos.below();
        BlockState ground = level.getBlockState(floor);
        if (dangerous(ground)) return false;
        if (aquatic) {
            if (!level.getFluidState(pos).is(FluidTags.WATER)) return false;
        } else if (!ground.isFaceSturdy(level, floor, Direction.UP)) return false;

        AABB box = entity.getDimensions(entity.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos));
        if (box.maxY > level.getMaxY() + 1 || !level.getWorldBorder().isWithinBounds(box)
                || !level.hasChunksAt(BlockPos.containing(box.minX - 1, box.minY, box.minZ - 1),
                        BlockPos.containing(box.maxX + 1, box.maxY, box.maxZ + 1))) return false;
        for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 1, box.minZ),
                BlockPos.containing(box.maxX - 1.0E-6, box.maxY - 1.0E-6, box.maxZ - 1.0E-6))) {
            BlockState state = level.getBlockState(cell);
            if (dangerous(state)) return false;
            if (cell.getY() >= pos.getY()) {
                if (aquatic && !state.getFluidState().is(FluidTags.WATER)) return false;
                if (!aquatic && !state.getFluidState().isEmpty()) return false;
            }
        }
        return level.noCollision(entity, box)
                && level.getEntities(entity, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator()).isEmpty();
    }

    private static boolean dangerous(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.PORTALS)
                || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE)
                || state.getFluidState().is(FluidTags.LAVA);
    }
}
