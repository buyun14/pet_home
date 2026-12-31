package com.github.yzqdev.pethome.recall;

import com.github.yzqdev.pethome.platform.PlatformServices;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** 罗盘和灯笼共用的短期票据。停止续期后自动释放，不修改原版 /forceload。 */
public final class ChunkLoader {
    public static final int REFRESH_INTERVAL = 20;
    public static final int TICKET_LIFETIME = REFRESH_INTERVAL * 2;

    private ChunkLoader() {}

    /** 同区块的多个请求续期同一票据，任一请求结束都不会提前撤销其他请求的票据。 */
    public static void refresh(ServerLevel level, BlockPos pos, int entityTickingRadius) {
        int radius = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(FullChunkStatus.ENTITY_TICKING);
        PlatformServices.get().tickets().refresh(level, ChunkPos.containing(pos), radius + entityTickingRadius);
    }
}
