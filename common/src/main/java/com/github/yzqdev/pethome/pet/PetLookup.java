package com.github.yzqdev.pethome.pet;

import com.github.yzqdev.pethome.storage.PetRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.UUID;
import javax.annotation.Nullable;

/** 只查询已加载实体与维度，不加载区块。 */
public final class PetLookup {
    private PetLookup() {}

    /**
     * 档案是否失效（宠物实体确实已不在该坐标的已加载区块里）。
     * 判据：目标维度存在 + 坐标所在区块已加载（实体若还在必能被 {@code getEntity} 找到）→ 查不到即实体已消失。
     * 区块未加载时判为「暂时够不着」（不失效），因为召回的强载队列能把宠物拉回来。
     */
    public static boolean isRecordStale(ServerPlayer player, PetRecord record) {
        UUID uuid;
        try {
            uuid = UUID.fromString(record.entityUuid());
        } catch (IllegalArgumentException e) {
            return true;
        }
        ServerLevel level = resolveServerLevel(player.level().getServer(), record.dimension());
        if (level == null) {
            return false;
        }
        if (level.getEntity(uuid) != null) {
            return false;
        }
        BlockPos pos = new BlockPos(record.x(), record.y(), record.z());
        return level.isPositionEntityTicking(pos) && level.areEntitiesLoaded(ChunkPos.pack(pos));
    }

    @Nullable
    public static ServerLevel resolveServerLevel(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** 跨维度按 Entity UUID 找实体（本侧 {@code ServerLevel#getEntityInAnyDimension}）；UUID 格式非法返回 {@code null}。 */
    @Nullable
    public static Entity findEntityByEntityUuid(ServerPlayer player, String entityUuid) {
        try {
            UUID uuid = UUID.fromString(entityUuid);
            return player.level().getEntityInAnyDimension(uuid);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
