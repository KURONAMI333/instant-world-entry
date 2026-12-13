package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import net.minecraft.client.multiplayer.LevelLoadStatusManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21.1: mirror the vanilla loading-packets signal into the state machine. */
@Mixin(LevelLoadStatusManager.class)
public abstract class LevelLoadStatusManagerMixin {
    @Inject(method = "loadingPacketsReceived", at = @At("HEAD"))
    private void instantworldentry$packets(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().recordPacketsReceived();
    }
}
