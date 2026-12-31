package com.github.yzqdev.pethome.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/** 跟随宠物离开可见区块的持久记录。只把主动暂停写入存档，重试状态属于本次请求。 */
public class LanternRequest {
    private final String entityType;
    private final long timestamp;
    private final String nametag;

    private final UUID petUUID;
    private final UUID ownerUUID;

    private final BlockPos chunkPosition;

    /** 宠物卸载时所在的维度（如 minecraft:the_nether）：灯笼要到这个维度找实体，而不是在自己维度里空找 */
    private final String dimension;
    private boolean paused;
    private int failures;
    private long retryAfter;

    public boolean isPaused() { return paused; }
    void setPaused(boolean value) { paused = value; }
    public long retryAfter() { return retryAfter; }
    public void retryNow() {
        failures = 0;
        retryAfter = 0;
    }

    /** 救援区块再次卸载时，坐标变化不应重置失败退避。 */
    public void inheritRetry(LanternRequest previous) {
        if (petUUID.equals(previous.petUUID) && ownerUUID.equals(previous.ownerUUID)) {
            failures = previous.failures;
            retryAfter = previous.retryAfter;
        }
    }

    public void backOff(long now) {
        failures = Math.min(failures + 1, 3);
        retryAfter = now + switch (failures) {
            case 1 -> 600;   // 30 秒
            case 2 -> 2400;  // 2 分钟
            default -> 12000; // 10 分钟
        };
    }

    public LanternRequest(UUID petUUID, String entityType, UUID ownerUUID, BlockPos chunkPosition, long timestamp, String nametag, String dimension) {
        this(petUUID, entityType, ownerUUID, chunkPosition, timestamp, nametag, dimension, false);
    }

    public LanternRequest(UUID petUUID, String entityType, UUID ownerUUID, BlockPos chunkPosition, long timestamp,
                          String nametag, String dimension, boolean paused) {
        this.paused = paused;
        this.petUUID = petUUID;
        this.entityType = entityType;
        this.chunkPosition = chunkPosition;
        this.ownerUUID = ownerUUID;
        this.timestamp = timestamp;
        this.nametag = nametag;
        this.dimension = dimension;
    }

    public UUID getPetUUID() {
        return petUUID;
    }

    public String getEntityTypeLoc() {
        return this.entityType;
    }

    @Nullable
    public EntityType<?> getEntityType() {
        Identifier id = Identifier.tryParse(this.entityType);
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getNametag() {
        return this.nametag;
    }

    public String getDimension() {
        return this.dimension;
    }

    /** 把存档里的维度字符串解析回 {@code ResourceKey<Level>}；非法时返回 {@code null}。 */
    @Nullable
    public ResourceKey<Level> getDimensionKey() {
        Identifier id = Identifier.tryParse(this.dimension);
        return id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
    }

    public BlockPos getChunkPosition() {
        return chunkPosition;
    }

    /** 调试/消息用展示串：有自定义名时 {@code 名字|实体类型}，否则仅实体类型。 */
    public String toString() {
        if (getNametag() == null || getNametag().isEmpty()) {
            return this.entityType;
        } else {
            return getNametag() + "|" + this.entityType;
        }
    }
}
