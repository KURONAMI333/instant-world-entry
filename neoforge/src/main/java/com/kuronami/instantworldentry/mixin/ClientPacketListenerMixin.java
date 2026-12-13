package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1: record the transition kind when vanilla starts waiting for the new
 * level. A portal reason or a target dimension means a dimension change;
 * anything else (login) is the initial join.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;"
            + "Lnet/minecraft/client/multiplayer/ClientLevel;"
            + "Lnet/minecraft/client/gui/screens/ReceivingLevelScreen$Reason;"
            + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V",
            at = @At("HEAD"))
    private void instantworldentry$startWaiting(LocalPlayer player, ClientLevel level,
                                                ReceivingLevelScreen.Reason reason,
                                                ResourceKey<Level> toDimension,
                                                ResourceKey<Level> fromDimension, CallbackInfo ci) {
        EntryTransitionStateMachine machine = EntryTransitionStateMachine.shared();
        if (player == null || level == null) {
            machine.disconnect();
            return;
        }
        long now = System.currentTimeMillis();
        if (reason != ReceivingLevelScreen.Reason.OTHER || toDimension != null) {
            machine.beginDimensionChange(now);
        } else {
            machine.beginInitialJoin(now);
        }
    }
}
