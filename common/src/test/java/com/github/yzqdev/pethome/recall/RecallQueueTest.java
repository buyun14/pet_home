package com.github.yzqdev.pethome.recall;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecallQueueTest {
    @Test
    void cancelledSnapshotCannotOperateOnReplacement() {
        var queue = new RecallQueue();
        UUID id = UUID.randomUUID();
        var request = new RecallQueue.Request(id, UUID.randomUUID(), UUID.randomUUID(), 200L, true);
        var replacement = new RecallQueue.Request(id, request.ownerId(), request.targetId(), 200L, true);
        assertTrue(queue.offer(request));
        assertFalse(queue.offer(replacement));
        var snapshot = queue.snapshot();
        queue.cancel(id);
        assertTrue(queue.offer(replacement));
        assertFalse(queue.current(snapshot.getFirst()));
        assertTrue(queue.current(replacement));
    }

    @Test
    void boundedRotationAndExplicitOverrides() {
        var queue = new RecallQueue();
        UUID owner = UUID.randomUUID();
        var first = new RecallQueue.Request(UUID.randomUUID(), owner, UUID.randomUUID(), 200, false);
        queue.offer(first);
        for (int i = 0; i < 999; i++) {
            queue.offer(new RecallQueue.Request(UUID.randomUUID(), owner, UUID.randomUUID(), 200, false));
        }
        assertSame(first, queue.nextBatch(32).getFirst());
        var next = queue.nextBatch(32);
        assertEquals(32, next.size());
        assertFalse(next.contains(first));
        var manual = new RecallQueue.Request(first.petId(), owner, first.targetId(), 250, true);
        assertTrue(queue.offer(manual));
        assertFalse(queue.offer(first));
        assertFalse(queue.current(first));
        assertTrue(queue.current(manual));
        assertSame(manual, queue.nextBatch(1).getFirst());
        assertFalse(queue.nextBatch(32).contains(manual));
    }
}
