package com.l1tton.dreamsmod.client.mixin.combat;

import com.l1tton.dreamsmod.client.feature.combat.AimAssistController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerAimMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	/**
	 * 1.3 Smooth Aim Assist: runs every render frame while mouse is grabbed via turnPlayer(deltaTimeSeconds).
	 * Target: MouseHandler.turnPlayer(double) L340-366.
	 */
	@Inject(method = "turnPlayer", at = @At("TAIL"))
	private void dreamsmod$applySmoothAimAssist(double mousea, CallbackInfo ci) {
		AimAssistController.onTurnPlayer(this.minecraft, mousea);
	}
}
