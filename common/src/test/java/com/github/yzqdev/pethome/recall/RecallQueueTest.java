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
}
