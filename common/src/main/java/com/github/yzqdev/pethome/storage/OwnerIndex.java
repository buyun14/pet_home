package com.github.yzqdev.pethome.storage;

import java.util.*;
import java.util.function.Function;

/** 主键与主人索引一起维护。仅主键表参与存档，读档时通过 put 重建索引。 */
final class OwnerIndex<T> {
    private final Map<UUID, T> entries = new LinkedHashMap<>();
    private final Map<UUID, Set<UUID>> byOwner = new HashMap<>();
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

    boolean hasOwner(UUID owner) {
        return byOwner.containsKey(owner);
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    List<T> forOwner(UUID owner) {
        Set<UUID> ids = byOwner.getOrDefault(owner, Set.of());
        List<T> result = new ArrayList<>(ids.size());
        for (UUID id : ids) result.add(entries.get(id));
        return result;
    }

    Map<UUID, T> entries() {
        return Collections.unmodifiableMap(entries);
    }
}
