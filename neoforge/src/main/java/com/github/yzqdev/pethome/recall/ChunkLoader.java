package com.github.yzqdev.pethome.recall;

import com.github.yzqdev.pethome.PetHomeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** 罗盘和灯笼共用的短期票据。停止续期后自动释放，不修改原版 /forceload。 */
public final class ChunkLoader {
    public static final DeferredRegister<TicketType> TICKETS =
            DeferredRegister.create(Registries.TICKET_TYPE, PetHomeMod.MODID);
    public static final int REFRESH_INTERVAL = 20;
    private static final Supplier<TicketType> RECALL = TICKETS.register("pet_recall",
            () -> new TicketType(REFRESH_INTERVAL * 2, TicketType.FLAG_LOADING
                    | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE
                    | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));

    private ChunkLoader() {}

    /** 同区块的多个请求续期同一票据，任一请求结束都不会提前撤销其他请求的票据。 */
    public static void refresh(ServerLevel level, BlockPos pos, int entityTickingRadius) {
        int radius = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(FullChunkStatus.ENTITY_TICKING);
        level.getChunkSource().addTicketWithRadius(RECALL.get(), ChunkPos.containing(pos), radius + entityTickingRadius);
    }
}
