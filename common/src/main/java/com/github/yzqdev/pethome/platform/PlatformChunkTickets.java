package com.github.yzqdev.pethome.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** 续期短时票据，半径沿用原版 addTicketWithRadius 的语义。 */
@FunctionalInterface
public interface PlatformChunkTickets {
    void refresh(ServerLevel level, ChunkPos chunk, int radius);
}
