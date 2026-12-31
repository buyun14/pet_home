package com.github.yzqdev.pethome.client.compass;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompassListStateTest {
    private final CompassListState state = new CompassListState();
    private final UUID first = UUID.randomUUID();

    @Test
    void changingSelectionOrClosingRequiresNewConfirmation() {
        state.select(first);
        assertTrue(state.armForget(first));
        assertFalse(state.select(first));
        assertEquals(first, state.pendingForget());
        state.select(UUID.randomUUID());
        assertNull(state.pendingForget());
        state.select(first);
        assertTrue(state.armForget(first));
        state.resetTransient();
        assertNull(state.pendingForget());
    }

    @Test
    void confirmationCanOnlyBeConsumedOnceForTheSamePet() {
        assertTrue(state.armForget(first));
        assertTrue(state.armForget(UUID.randomUUID()));
        assertTrue(state.armForget(first));
        assertFalse(state.armForget(first));
        assertNull(state.pendingForget());
        assertTrue(state.armForget(first));
    }
}
