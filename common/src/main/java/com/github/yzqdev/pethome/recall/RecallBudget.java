package com.github.yzqdev.pethome.recall;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 整个存档共用。按来源维度与区块合并异步探测和短期票据。
 * 仅主线程访问 slots，IO 完成回调不读写世界。每刻至多启动一次探测、签发一张新票据。
 */
public final class RecallBudget {
    public enum Result { BUSY, WAITING, MISSING }

    private record Source(ResourceKey<Level> dimension, long chunk) {}

    private static final class Slot {
        final CompletableFuture<Boolean> exists;
        long lastUse;
        long lastTicket = Long.MIN_VALUE;

        Slot(ServerLevel level, ChunkPos chunk) {
            if (level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null) {
                exists = CompletableFuture.completedFuture(true);
            } else {
                // 不在主线程打开 region 文件，不为损坏或已删除的来源坐标签发生成票据。
                var status = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"));
                exists = level.getChunkSource().chunkScanner().scanChunk(chunk, status)
                        .thenApply(ignored -> status.getResult() instanceof CompoundTag tag
                                && "minecraft:full".equals(tag.getStringOr("Status", "")))
                        .exceptionally(error -> false);
            }
        }
    }

    private final Map<Source, Slot> slots = new HashMap<>();
    private long tick = Long.MIN_VALUE;
    private boolean startedProbe, issuedTicket;
    private int moves;

    private void advance(long time) {
        if (tick == time) return;
        tick = time;
        moves = 0;
        startedProbe = issuedTicket = false;
        // 任务完成后，已签发的票据仍会存活到原版超时。不可提前腾出同一并发名额。
        if (!slots.isEmpty()) slots.values().removeIf(slot -> time - slot.lastUse > ChunkLoader.REFRESH_INTERVAL
                && (slot.lastTicket == Long.MIN_VALUE || time - slot.lastTicket >= ChunkLoader.TICKET_LIFETIME)
                && (slot.exists.isDone() || time - slot.lastUse > 200));
    }

    public boolean tryMove(long time, int limit) {
        advance(time);
        if (moves >= limit) return false;
        moves++;
        return true;
    }

    public Result request(ServerLevel level, BlockPos pos, long time, int concurrency) {
        advance(time);
        if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) return Result.MISSING;
        ChunkPos chunk = ChunkPos.containing(pos);
        Source source = new Source(level.dimension(), chunk.pack());
        Slot slot = slots.get(source);
        if (slot == null) {
            if (startedProbe || slots.size() >= concurrency) return Result.BUSY;
            startedProbe = true;
            slot = new Slot(level, chunk);
            slots.put(source, slot);
        }
        slot.lastUse = time;
        if (!slot.exists.isDone()) return Result.WAITING;
        if (!slot.exists.getNow(false)) return Result.MISSING;
        if (slot.lastTicket == Long.MIN_VALUE) {
            if (issuedTicket) return Result.BUSY;
            issuedTicket = true;
        } else if (time - slot.lastTicket < ChunkLoader.REFRESH_INTERVAL) {
            return Result.WAITING;
        }
        ChunkLoader.refresh(level, pos, 0);
        slot.lastTicket = time;
        return Result.WAITING;
    }
}
