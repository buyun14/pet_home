package com.github.yzqdev.pethome.storage;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OwnerIndexTest {
    private record Value(UUID owner, int version) {}

    private final OwnerIndex<Value> index = new OwnerIndex<>(Value::owner);
    private final UUID pet = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();

    @Test
    void transferUnlinksOldOwnerAndQueriesAreSnapshots() {
        var before = new Value(owner, 1);
        var after = new Value(UUID.randomUUID(), 2);
        assertTrue(index.put(pet, before));
        var snapshot = index.forOwner(owner);
        assertTrue(index.put(pet, after));
        assertEquals(List.of(before), snapshot);
        assertTrue(index.forOwner(owner).isEmpty());
        assertEquals(List.of(after), index.forOwner(after.owner()));
        assertTrue(index.remove(pet));
        assertTrue(index.forOwner(after.owner()).isEmpty());
        assertFalse(index.remove(pet));
    }

    @Test
    void refreshPreservesOrderAndIgnoresIdenticalSnapshots() {
        assertTrue(index.put(pet, new Value(owner, 1)));
        var second = new Value(owner, 2);
        index.put(UUID.randomUUID(), second);
        assertFalse(index.put(pet, new Value(owner, 1)));
        var moved = new Value(owner, 3);
        assertTrue(index.put(pet, moved));
        assertEquals(List.of(moved, second), index.forOwner(owner));
        assertThrows(UnsupportedOperationException.class, () -> index.entries().clear());
    }
}
