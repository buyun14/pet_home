package com.github.yzqdev.pethome.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.Level;

import java.util.*;

/** 按原顺序持久化。床坐标索引保留旧维度字符串，重复 UUID 通过计数避免误删。 */
final class RespawnRequestStore {
    private final List<RespawnRequest> requests = new ArrayList<>();
    private final Map<BlockPos, List<RespawnRequest>> byBed = new HashMap<>();
    private final Map<UUID, Integer> byEntity = new HashMap<>();

    List<RespawnRequest> snapshot() {
        return List.copyOf(requests);
    }

    void add(RespawnRequest request) {
        requests.add(request);
        byBed.computeIfAbsent(request.bedPosition().immutable(), ignored -> new ArrayList<>()).add(request);
        entityId(request).ifPresent(id -> byEntity.merge(id, 1, Integer::sum));
    }

    boolean remove(RespawnRequest request) {
        if (!requests.remove(request)) return false;
        var atBed = byBed.get(request.bedPosition());
        atBed.remove(request);
        if (atBed.isEmpty()) byBed.remove(request.bedPosition());
        entityId(request).ifPresent(id -> byEntity.computeIfPresent(id, (key, n) -> n == 1 ? null : n - 1));
        return true;
    }

    static Optional<UUID> entityId(RespawnRequest request) {
        return request.entityData().getIntArray("UUID")
                .filter(a -> a.length == 4).map(UUIDUtil::uuidFromIntArray);
    }

    boolean contains(UUID entityId) {
        return byEntity.containsKey(entityId);
    }

    List<RespawnRequest> at(Level level, BlockPos pos) {
        return byBed.getOrDefault(pos, List.of()).stream()
                .filter(r -> RespawnRequest.matchesDimension(r.dimension(), level.dimension())).toList();
    }
}
