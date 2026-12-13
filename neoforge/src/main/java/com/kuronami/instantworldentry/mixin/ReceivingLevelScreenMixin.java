package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import com.kuronami.instantworldentry.InstantEntryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * 1.21.1: after the vanilla tick, close the screen early only when the shared
 * state machine says so. The vanilla finish supplier is the level-ready
 * signal; packets are recorded by {@link LevelLoadStatusManagerMixin}. The
 * dummy supplier used while {@code Minecraft#setLevel} swaps the level is
 * safe here because no transition has been recorded for it yet (state stays
 * IDLE), and the screen is never closed while player or level is missing.
 */
@Mixin(ReceivingLevelScreen.class)
public abstract class ReceivingLevelScreenMixin {
    @Shadow
    private BooleanSupplier levelReceived;

    @Inject(method = "tick", at = @At("RETURN"))
    private void instantworldentry$tick(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (minecraft.screen != (Screen) (Object) this) {
            return;
        }
        boolean chunkReady = this.levelReceived.getAsBoolean();
        EntryTransitionStateMachine machine = EntryTransitionStateMachine.shared();
        EntryTransitionStateMachine.Decision decision = machine.evaluate(
                InstantEntryConfig.current(), System.currentTimeMillis(),
                machine.isPacketsReceived(), chunkReady, true);
        if (decision.shouldClose()) {
            ((Screen) (Object) this).onClose();
        }
    }

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void instantworldentry$background(GuiGraphics graphics, int mouseX, int mouseY,
                                              float partialTick, CallbackInfo ci) {
        if (EntryTransitionStateMachine.shared()
                .shouldSuppressBackground(InstantEntryConfig.current())) {
            ci.cancel();
        }
    }

    @Inject(method = "onClose", at = @At("RETURN"))
    private void instantworldentry$closed(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().reset();
    }
}
