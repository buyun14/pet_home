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

/**
 * 迷途灯笼召回请求（PHWorldData 持久化）：宠物处于跟随态随区块卸载时由 ServerEvent.onEntityLeaveWorld 写入，
 * WaywardLanternBlockEntity 按 64 格内玩家拉取，按 {@link #getDimensionKey()} 到宠物所在维度强载区块找实体并传回灯笼旁。
 */
public class LanternRequest {
    private final String entityType;
    private final long timestamp;
    private final String nametag;

    private final UUID petUUID;
    private final UUID ownerUUID;

    private final BlockPos chunkPosition;

    /** 宠物卸载时所在的维度（如 minecraft:the_nether）：灯笼要到这个维度找实体，而不是在自己维度里空找 */
    private final String dimension;

    public LanternRequest(UUID petUUID, String entityType, UUID ownerUUID, BlockPos chunkPosition, long timestamp, String nametag, String dimension) {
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
