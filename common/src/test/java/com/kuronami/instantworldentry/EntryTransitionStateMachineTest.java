package com.kuronami.instantworldentry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntryTransitionStateMachineTest {
    private static InstantEntryConfig config(boolean skipInitial, boolean fastDimension,
                                             int minWaitMs, int maxWaitMs) {
        return new InstantEntryConfig(true, skipInitial, fastDimension, minWaitMs, maxWaitMs, true, true);
    }

    @Test
    void initialJoinDefaultWaitsForChunks() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginInitialJoin(0L);
        InstantEntryConfig cfg = config(false, true, 0, 1500);

        // Packets alone do not close a default first entry.
        EntryTransitionStateMachine.Decision packetsOnly =
                machine.evaluate(cfg, 10L, true, false, true);
        assertFalse(packetsOnly.shouldClose());

        EntryTransitionStateMachine.Decision chunkReady =
                machine.evaluate(cfg, 10L, true, true, true);
        assertTrue(chunkReady.shouldClose());
        assertFalse(chunkReady.isForcedTimeout());
    }

    @Test
    void initialJoinSkipClosesOnPackets() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginInitialJoin(0L);
        InstantEntryConfig cfg = config(true, true, 0, 1500);

        EntryTransitionStateMachine.Decision beforePackets =
                machine.evaluate(cfg, 10L, false, false, true);
        assertFalse(beforePackets.shouldClose());

        EntryTransitionStateMachine.Decision packets =
                machine.evaluate(cfg, 10L, true, false, true);
        assertTrue(packets.shouldClose());
        assertFalse(packets.isForcedTimeout());
    }

    @Test
    void initialJoinDefaultDoesNotTimeoutRelease() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginInitialJoin(0L);
        InstantEntryConfig cfg = config(false, true, 0, 1500);

        EntryTransitionStateMachine.Decision decision =
                machine.evaluate(cfg, 5000L, true, false, true);
        assertFalse(decision.shouldClose());
        assertFalse(decision.isForcedTimeout());
    }

    @Test
    void dimensionChangeFastClosesOnPackets() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(1000L);
        InstantEntryConfig cfg = config(false, true, 0, 1500);

        EntryTransitionStateMachine.Decision packets =
                machine.evaluate(cfg, 1010L, true, false, true);
        assertTrue(packets.shouldClose());
        assertFalse(packets.isForcedTimeout());
    }

    @Test
    void dimensionChangeTimeoutForceReleases() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        // Minimum wait equals the timeout, so packet arrival alone cannot
        // close before the timeout; at the timeout it must force-release.
        InstantEntryConfig cfg = config(false, true, 1500, 1500);

        EntryTransitionStateMachine.Decision before =
                machine.evaluate(cfg, 1499L, true, false, true);
        assertFalse(before.shouldClose());

        EntryTransitionStateMachine.Decision atTimeout =
                machine.evaluate(cfg, 1500L, true, false, true);
        assertTrue(atTimeout.shouldClose());
        assertTrue(atTimeout.isForcedTimeout());
    }

    @Test
    void dimensionChangeSlowModeWaitsForChunksAndNeverTimesOut() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        InstantEntryConfig cfg = config(false, false, 0, 1500);

        EntryTransitionStateMachine.Decision packets =
                machine.evaluate(cfg, 5000L, true, false, true);
        assertFalse(packets.shouldClose());

        EntryTransitionStateMachine.Decision chunk =
                machine.evaluate(cfg, 5000L, true, true, true);
        assertTrue(chunk.shouldClose());
        assertFalse(chunk.isForcedTimeout());
    }

    @Test
    void minSafeWaitDelaysClose() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        InstantEntryConfig cfg = config(false, true, 500, 10000);

        assertFalse(machine.evaluate(cfg, 499L, true, false, true).shouldClose());
        assertTrue(machine.evaluate(cfg, 500L, true, false, true).shouldClose());
    }

    @Test
    void neverClosesWhilePlayerOrLevelNotReady() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        InstantEntryConfig cfg = config(false, true, 0, 1500);

        EntryTransitionStateMachine.Decision decision =
                machine.evaluate(cfg, 5000L, true, true, false);
        assertFalse(decision.shouldClose());
        assertFalse(decision.isForcedTimeout());
    }

    @Test
    void idleAndDisconnectedNeverClose() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        InstantEntryConfig cfg = config(true, true, 0, 1500);
        assertFalse(machine.evaluate(cfg, 60000L, true, true, true).shouldClose());

        machine.disconnect();
        assertEquals(EntryTransitionStateMachine.State.DISCONNECTED, machine.state());
        assertFalse(machine.evaluate(cfg, 60000L, true, true, true).shouldClose());
    }

    @Test
    void disconnectResetsReadinessForReconnect() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        machine.recordPacketsReceived();
        machine.recordChunkReady();
        assertTrue(machine.isPacketsReceived());
        assertTrue(machine.isChunkReady());

        machine.disconnect();
        assertFalse(machine.isPacketsReceived());
        assertFalse(machine.isChunkReady());
        assertEquals(0L, machine.elapsedMs(99999L));

        // Reconnect as a fresh initial join: stale readiness must not leak.
        machine.beginInitialJoin(10000L);
        InstantEntryConfig cfg = config(false, true, 0, 1500);
        assertFalse(machine.evaluate(cfg, 10010L, false, false, true).shouldClose());
        assertTrue(machine.evaluate(cfg, 10010L, false, true, true).shouldClose());
    }

    @Test
    void resetReturnsToIdleAndClearsFlags() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        machine.recordPacketsReceived();
        machine.reset();
        assertEquals(EntryTransitionStateMachine.State.IDLE, machine.state());
        assertFalse(machine.isPacketsReceived());
        assertFalse(machine.isChunkReady());
    }

    @Test
    void disabledConfigNeverClosesOrSuppresses() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        InstantEntryConfig cfg = new InstantEntryConfig(false, true, true, 0, 1500, true, true);

        EntryTransitionStateMachine.Decision decision =
                machine.evaluate(cfg, 5000L, true, true, true);
        assertFalse(decision.shouldClose());
        assertFalse(decision.isSuppressBackground());
        assertFalse(machine.shouldSuppressBackground(cfg));
    }

    @Test
    void backgroundSuppressedOnlyForDimensionChange() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        InstantEntryConfig cfg = config(false, true, 0, 1500);

        machine.beginInitialJoin(0L);
        assertFalse(machine.shouldSuppressBackground(cfg));
        assertFalse(machine.evaluate(cfg, 10L, true, true, true).isSuppressBackground());

        machine.beginDimensionChange(0L);
        assertTrue(machine.shouldSuppressBackground(cfg));
        assertTrue(machine.evaluate(cfg, 10L, true, false, true).isSuppressBackground());

        InstantEntryConfig noSuppress =
                new InstantEntryConfig(true, false, true, 0, 1500, true, false);
        assertFalse(machine.shouldSuppressBackground(noSuppress));
    }

    @Test
    void recordedPacketsPersistAcrossEvaluations() {
        EntryTransitionStateMachine machine = new EntryTransitionStateMachine();
        machine.beginDimensionChange(0L);
        machine.recordPacketsReceived();
        InstantEntryConfig cfg = config(false, true, 100, 10000);

        assertFalse(machine.evaluate(cfg, 50L, false, false, true).shouldClose());
        // The earlier packet record still counts once the minimum wait passed.
        assertTrue(machine.evaluate(cfg, 100L, false, false, true).shouldClose());
    }
}
