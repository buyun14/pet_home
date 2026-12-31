package com.github.yzqdev.pethome.platform;

import com.github.yzqdev.pethome.PHConstants;
import com.github.yzqdev.pethome.recall.ChunkLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class NeoForgeChunkTickets implements PlatformChunkTickets {
    public static final DeferredRegister<TicketType> TICKETS =
            DeferredRegister.create(Registries.TICKET_TYPE, PHConstants.MOD_ID);
    private static final Supplier<TicketType> RECALL = TICKETS.register("pet_recall",
            () -> new TicketType(ChunkLoader.REFRESH_INTERVAL * 2, TicketType.FLAG_LOADING
                    | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE
                    | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));

    @Override
    public void refresh(ServerLevel level, ChunkPos chunk, int radius) {
        level.getChunkSource().addTicketWithRadius(RECALL.get(), chunk, radius);
    }
}
