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

    private CompassEntry entry(String status, boolean net, boolean home, int command) {
        return new CompassEntry(UUID.randomUUID(), "Wolf", "minecraft:wolf", "minecraft:overworld",
                1, 2, 3, 12, false, true, net, net ? "net" : "recall", false, true,
                20, -1, 0, command, "",
                home ? new CompassEntry.Home("minecraft:overworld", 20, 60, 20, false) : null, status, 0);
    }

    @Test
    void rescueAndTrackingDoNotRequireTeleportPermission() {
        var waiting = entry("waiting", false, true, 2);
        assertEquals(java.util.List.of(CompassEntry.Action.TRACK, CompassEntry.Action.RESCUE, CompassEntry.Action.PAUSE_RESCUE),
                waiting.actions(false, false, false));
        assertEquals(java.util.List.of(CompassEntry.Action.UNTRACK, CompassEntry.Action.RESCUE, CompassEntry.Action.TO_PLAYER),
                entry("paused", false, false, 2).actions(false, true, true));
        assertTrue(entry("", true, true, 1).actions(true, true, false).isEmpty());
        assertFalse(CompassEntry.Filter.FOLLOW.accepts(waiting));
    }

    @Test
    void filteringKeepsHitTestingAndConfirmationInSync() {
        var lost = entry("unbound", false, false, 2);
        var following = entry("", false, true, 2);
        var stored = entry("", true, false, 1);
        state.addEntry(lost);
        state.addEntry(following);
        state.addEntry(stored);
        state.computeRowTops();
        assertEquals(1, state.hitTest(state.rowHeightOf(lost)));
        assertEquals(2, state.firstVisibleIndex(state.rowTop(2)));
        state.armForget(following.petId());
        state.scrollBy(999);
        state.filter(CompassEntry.Filter.FOLLOW);
        state.computeRowTops();
        assertEquals(0, state.scrollY());
        assertNull(state.pendingForget());
        assertEquals(java.util.List.of(following), state.entries());
        assertEquals(state.rowHeightOf(following), state.totalContentHeight());
        state.filter(CompassEntry.Filter.LOST);
        state.clearEntries();
        state.addEntry(following);
        state.computeRowTops();
        assertTrue(state.isEmpty());
        assertEquals(0, state.totalContentHeight());
    }
}
