package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import com.kuronami.instantworldentry.InstantEntryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3: after the vanilla tick, close early only when the state machine says
 * so (packet arrival on a fast dimension change, or the timeout release).
 * The background is suppressed only for dimension changes; first entry keeps
 * the vanilla panorama background. Note the screen is read through
 * {@code Minecraft.gui.screen()} here — {@code Gui#setScreen} is the plain
 * setter, while {@code Minecraft#setScreenAndShow} additionally forces a
 * render frame, and this mixin must not confuse the two.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Shadow
    private LevelLoadTracker loadTracker;

    @Shadow
    private LevelLoadingScreen.Reason reason;

    @Inject(method = "tick", at = @At("RETURN"))
    private void instantworldentry$tick(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (minecraft.gui.screen() != (Screen) (Object) this) {
            return;
        }
        EntryTransitionStateMachine machine = EntryTransitionStateMachine.shared();
        boolean chunkReady = this.loadTracker.isLevelReady();
        EntryTransitionStateMachine.Decision decision = machine.evaluate(
                InstantEntryConfig.current(), System.currentTimeMillis(),
                machine.isPacketsReceived(), chunkReady, true);
        if (decision.shouldClose()) {
            ((Screen) (Object) this).onClose();
        }
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void instantworldentry$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                              float partialTick, CallbackInfo ci) {
        if (this.reason != LevelLoadingScreen.Reason.OTHER
                && EntryTransitionStateMachine.shared()
                        .shouldSuppressBackground(InstantEntryConfig.current())) {
            ci.cancel();
        }
    }

    @Inject(method = "onClose", at = @At("RETURN"))
    private void instantworldentry$closed(CallbackInfo ci) {
        EntryTransitionStateMachine.shared().reset();
    }
}
