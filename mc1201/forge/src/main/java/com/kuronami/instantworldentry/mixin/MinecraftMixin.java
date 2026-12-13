package com.kuronami.instantworldentry.mixin;

import com.kuronami.instantworldentry.EntryTransitionStateMachine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20.1: leaving a world clears every recorded transition fact. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void instantworldentry$clear(Screen screen, CallbackInfo ci) {
        EntryTransitionStateMachine.shared().disconnect();
    }
}
