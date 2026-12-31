package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

final class FabricChunkTickets implements PlatformChunkTickets {
    private static final TicketType RECALL = Registry.register(BuiltInRegistries.TICKET_TYPE,
            Identifier.fromNamespaceAndPath(PHConstants.MOD_ID, "pet_recall"),
            new TicketType(ChunkLoader.REFRESH_INTERVAL * 2, TicketType.FLAG_LOADING
                    | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE
                    | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));

    @Override
    public void refresh(ServerLevel level, ChunkPos chunk, int radius) {
        level.getChunkSource().addTicketWithRadius(RECALL, chunk, radius);
    }
}
