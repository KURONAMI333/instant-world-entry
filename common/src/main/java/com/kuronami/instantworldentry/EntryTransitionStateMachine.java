package com.kuronami.instantworldentry;

/**
 * Pure-Java decision core for the world-entry screens. Loader mixins feed it
 * transition events (initial join, dimension change, loading packets, chunk
 * readiness, disconnect) plus the vanilla player/level readiness facts, and it
 * answers three questions: close the loading screen now, suppress its
 * background, or force-release on timeout.
 *
 * <p>Safety contract: the machine never asks to close a screen while the
 * caller reports the player or the level is not ready yet, and it stays
 * inert in {@link State#IDLE} / {@link State#DISCONNECTED}. A disconnect
 * always clears the recorded readiness flags, so a reconnect starts clean.
 *
 * <p>Closing rules (all still require player and level to be ready):
 * <ul>
 *   <li>Initial join, default ({@code skipInitialWorldJoin == false}): close
 *       only once chunks are ready and {@code minSafeWaitMs} has elapsed.
 *       Vanilla timing is kept; there is no early timeout release.</li>
 *   <li>Initial join, {@code skipInitialWorldJoin == true}: close once the
 *       loading packets arrived (or chunks are ready) and the minimum wait
 *       elapsed, or force-release when {@code maxWaitTimeoutMs} elapsed
 *       after the packets arrived.</li>
 *   <li>Dimension change, {@code fastDimensionTransition == true}: same
 *       packet-based close as above, with the same timeout force-release.</li>
 *   <li>Dimension change, {@code fastDimensionTransition == false}: close
 *       only on chunk readiness (vanilla behaviour), no timeout release.</li>
 * </ul>
 * Background suppression applies only to dimension changes: on first entry
 * there is no previous frame to fall back to, so the vanilla background
 * stays (a suppressed background there would be a black screen).
 */
public final class EntryTransitionStateMachine {
    public enum State {
        IDLE,
        INITIAL_JOIN,
        DIMENSION_CHANGE,
        DISCONNECTED
    }

    /** Immutable outcome of one {@link #evaluate} call. */
    public static final class Decision {
        private final boolean shouldClose;
        private final boolean forcedTimeout;
        private final boolean suppressBackground;

        private Decision(boolean shouldClose, boolean forcedTimeout, boolean suppressBackground) {
            this.shouldClose = shouldClose;
            this.forcedTimeout = forcedTimeout;
            this.suppressBackground = suppressBackground;
        }

        public boolean shouldClose() {
            return shouldClose;
        }

        public boolean isForcedTimeout() {
            return forcedTimeout;
        }

        public boolean isSuppressBackground() {
            return suppressBackground;
        }
    }

    private static final EntryTransitionStateMachine SHARED = new EntryTransitionStateMachine();

    public static EntryTransitionStateMachine shared() {
        return SHARED;
    }

    private State state = State.IDLE;
    private long startedAtMs;
    private boolean packetsReceived;
    private boolean chunkReady;

    public synchronized void beginInitialJoin(long nowMs) {
        this.state = State.INITIAL_JOIN;
        this.startedAtMs = nowMs;
        this.packetsReceived = false;
        this.chunkReady = false;
    }

    public synchronized void beginDimensionChange(long nowMs) {
        this.state = State.DIMENSION_CHANGE;
        this.startedAtMs = nowMs;
        this.packetsReceived = false;
        this.chunkReady = false;
    }

    public synchronized void recordPacketsReceived() {
        if (this.state == State.INITIAL_JOIN || this.state == State.DIMENSION_CHANGE) {
            this.packetsReceived = true;
        }
    }

    public synchronized void recordChunkReady() {
        if (this.state == State.INITIAL_JOIN || this.state == State.DIMENSION_CHANGE) {
            this.chunkReady = true;
            this.packetsReceived = true;
        }
    }

    /** Disconnect clears recorded readiness; the next join begins from scratch. */
    public synchronized void disconnect() {
        this.state = State.DISCONNECTED;
        this.startedAtMs = 0L;
        this.packetsReceived = false;
        this.chunkReady = false;
    }

    public synchronized void reset() {
        this.state = State.IDLE;
        this.startedAtMs = 0L;
        this.packetsReceived = false;
        this.chunkReady = false;
    }

    public synchronized State state() {
        return state;
    }

    public synchronized boolean isPacketsReceived() {
        return packetsReceived;
    }

    public synchronized boolean isChunkReady() {
        return chunkReady;
    }

    public synchronized long elapsedMs(long nowMs) {
        if (this.state != State.INITIAL_JOIN && this.state != State.DIMENSION_CHANGE) {
            return 0L;
        }
        return Math.max(0L, nowMs - startedAtMs);
    }

    public synchronized boolean shouldSuppressBackground(InstantEntryConfig config) {
        return config != null
                && config.isEnabled()
                && config.isSuppressLoadingBackground()
                && this.state == State.DIMENSION_CHANGE;
    }

    /**
     * @param packetsNow caller-observed loading-packets signal for this tick
     * @param chunkNow caller-observed chunk/section-ready signal for this tick
     * @param playerAndLevelReady false while {@code player == null || level == null};
     *                            the screen is then never asked to close
     */
    public synchronized Decision evaluate(InstantEntryConfig config, long nowMs,
                                          boolean packetsNow, boolean chunkNow,
                                          boolean playerAndLevelReady) {
        InstantEntryConfig cfg = config != null ? config : InstantEntryConfig.defaults();
        boolean suppressBackground = shouldSuppressBackground(cfg);
        if (!cfg.isEnabled()
                || this.state == State.DISCONNECTED
                || this.state == State.IDLE
                || !playerAndLevelReady) {
            return new Decision(false, false, suppressBackground);
        }
        if (packetsNow) {
            this.packetsReceived = true;
        }
        if (chunkNow) {
            this.chunkReady = true;
            this.packetsReceived = true;
        }
        long elapsed = Math.max(0L, nowMs - startedAtMs);
        boolean packets = this.packetsReceived;
        boolean chunk = this.chunkReady;
        long effectiveTimeoutMs = Math.max(cfg.getMaxWaitTimeoutMs(), cfg.getMinSafeWaitMs());
        boolean timeoutElapsed = elapsed >= effectiveTimeoutMs;
        boolean minWaitElapsed = elapsed >= cfg.getMinSafeWaitMs();

        boolean shouldClose;
        boolean forcedTimeout = false;
        if (this.state == State.INITIAL_JOIN) {
            if (cfg.isSkipInitialWorldJoin()) {
                shouldClose = ((packets || chunk) && minWaitElapsed) || (packets && timeoutElapsed);
                forcedTimeout = packets && timeoutElapsed && !chunk;
            } else {
                shouldClose = chunk && minWaitElapsed;
            }
        } else {
            // DIMENSION_CHANGE
            if (cfg.isFastDimensionTransition()) {
                shouldClose = ((packets || chunk) && minWaitElapsed) || (packets && timeoutElapsed);
                forcedTimeout = packets && timeoutElapsed && !chunk;
            } else {
                shouldClose = chunk && minWaitElapsed;
            }
        }
        if (!shouldClose) {
            forcedTimeout = false;
        }
        return new Decision(shouldClose, forcedTimeout, suppressBackground);
    }
}
