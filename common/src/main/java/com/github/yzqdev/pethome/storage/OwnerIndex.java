package com.github.yzqdev.pethome.storage;

import java.util.*;
import java.util.function.Function;

/** 主键与主人索引一起维护。仅主键表参与存档，读档时通过 put 重建索引。 */
final class OwnerIndex<T> {
    private final Map<UUID, T> entries = new LinkedHashMap<>();
    private final Map<UUID, LinkedHashSet<UUID>> byOwner = new HashMap<>();
    private final Function<T, UUID> ownerOf;

    OwnerIndex(Function<T, UUID> ownerOf) {
        this.ownerOf = ownerOf;
    }

    T get(UUID id) {
        return entries.get(id);
    }

    boolean put(UUID id, T value) {
        T old = entries.get(id);
        if (value.equals(old)) return false;
        UUID owner = ownerOf.apply(value);
        if (old == null || !ownerOf.apply(old).equals(owner)) {
            if (old != null) unlink(id, old);
            byOwner.computeIfAbsent(owner, ignored -> new LinkedHashSet<>()).add(id);
        }
        entries.put(id, value);
        return true;
    }

    boolean remove(UUID id) {
        T old = entries.remove(id);
        if (old == null) return false;
        unlink(id, old);
        return true;
    }

    private void unlink(UUID id, T old) {
        UUID owner = ownerOf.apply(old);
        Set<UUID> ids = byOwner.get(owner);
        ids.remove(id);
        if (ids.isEmpty()) byOwner.remove(owner);
    }

    /** 轮流查看一小批候选，避免大量无法处理的请求挡住队尾。只改变运行时索引。 */
    List<T> rotate(UUID owner, int limit) {
        var ids = byOwner.get(owner);
        if (ids == null) return List.of();
        int count = Math.min(limit, ids.size());
        List<T> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID id = ids.removeFirst();
            ids.addLast(id);
            result.add(entries.get(id));
        }
        return result;
    }

    void prioritize(UUID owner, UUID id) {
        var ids = byOwner.get(owner);
        if (ids != null && ids.contains(id)) ids.addFirst(id);
    }

    boolean hasOwner(UUID owner) {
        return byOwner.containsKey(owner);
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    List<T> forOwner(UUID owner) {
        Set<UUID> ids = byOwner.get(owner);
        if (ids == null) return new ArrayList<>();
        List<T> result = new ArrayList<>(ids.size());
        for (UUID id : ids) result.add(entries.get(id));
        return result;
    }

    Map<UUID, T> entries() {
        return Collections.unmodifiableMap(entries);
    }
}
