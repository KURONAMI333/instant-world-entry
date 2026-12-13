package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import com.kuronami.instantworldentry.InstantEntryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1: after the vanilla tick, close early only when the state machine
 * says so. Chunk readiness mirrors the vanilla check (outside build height,
 * compiled chunk, spectator, dead); the packet flag is the screen's own
 * {@code loadingPacketsReceived} field. The screen is never closed while
 * the player or the level is missing.
 */
@Mixin(ReceivingLevelScreen.class)
public abstract class ReceivingLevelScreenMixin {
    @Shadow
    private boolean loadingPacketsReceived;

    @Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
    private void instantworldentry$packets(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().recordPacketsReceived();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void instantworldentry$tick(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (minecraft.screen != (Screen) (Object) this) {
            return;
        }
        BlockPos pos = minecraft.player.blockPosition();
        boolean chunkReady = minecraft.level.isOutsideBuildHeight(pos.getY())
                || (minecraft.levelRenderer != null && minecraft.levelRenderer.isChunkCompiled(pos))
                || minecraft.player.isSpectator()
                || !minecraft.player.isAlive();
        EntryTransitionStateMachine machine = EntryTransitionStateMachine.shared();
        EntryTransitionStateMachine.Decision decision = machine.evaluate(
                InstantEntryConfig.current(), System.currentTimeMillis(),
                this.loadingPacketsReceived, chunkReady, true);
        if (decision.shouldClose()) {
            ((Screen) (Object) this).onClose();
        }
    }

    @Inject(method = "onClose", at = @At("RETURN"))
    private void instantworldentry$closed(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().reset();
    }
}
