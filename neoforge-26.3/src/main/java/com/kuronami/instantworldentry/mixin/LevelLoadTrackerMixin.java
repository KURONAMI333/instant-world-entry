package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import com.kuronami.instantworldentry.InstantEntryConfig;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3: {@code isLevelReady()} waits {@code closeDelayMs} after the ready
 * state (500 ms for a freshly created singleplayer world). When suppression
 * is enabled the delay is shortened to 0 at construction, so readiness is
 * reported as soon as the chunk state is ready. The packet signal is also
 * mirrored into the state machine.
 */
@Mixin(LevelLoadTracker.class)
public abstract class LevelLoadTrackerMixin {
    @Shadow
    @Mutable
    private long closeDelayMs;

    @Inject(method = "<init>(J)V", at = @At("RETURN"))
    private void instantworldentry$shortenDelay(long delayMs, CallbackInfo ci) {
        InstantEntryConfig config = InstantEntryConfig.current();
        if (config.isEnabled() && config.isSuppressCloseDelayMs()) {
            this.closeDelayMs = 0L;
        }
    }

    @Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
    private void instantworldentry$packets(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().recordPacketsReceived();
    }
}
