package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 has no start-waiting helper: record the transition kind at the
 * packet handlers that create the receiving screen. Login is the initial
 * join; a respawn packet carrying a different dimension is a dimension
 * change (vanilla only swaps the level in that case).
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Shadow
    private Minecraft minecraft;

    @Unique
    private boolean instantworldentry$dimensionChange;

    @Inject(method = "handleLogin", at = @At("RETURN"))
    private void instantworldentry$login(ClientboundLoginPacket packet, CallbackInfo ci) {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null) {
            return;
        }
        EntryTransitionStateMachine.shared().beginInitialJoin(System.currentTimeMillis());
    }

    @Inject(method = "handleRespawn", at = @At("HEAD"))
    private void instantworldentry$respawnHead(ClientboundRespawnPacket packet, CallbackInfo ci) {
        this.instantworldentry$dimensionChange = false;
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        ResourceKey<Level> current = this.minecraft.player.level().dimension();
        this.instantworldentry$dimensionChange = !packet.getDimension().equals(current);
    }

    @Inject(method = "handleRespawn", at = @At("RETURN"))
    private void instantworldentry$respawnReturn(ClientboundRespawnPacket packet, CallbackInfo ci) {
        boolean dimensionChange = this.instantworldentry$dimensionChange;
        this.instantworldentry$dimensionChange = false;
        if (dimensionChange && this.minecraft != null
                && this.minecraft.player != null && this.minecraft.level != null) {
            EntryTransitionStateMachine.shared().beginDimensionChange(System.currentTimeMillis());
        }
    }
}
