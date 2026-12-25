package com.l1tton.dreamsmod.client.mixin.combat;

import com.l1tton.dreamsmod.client.feature.combat.AutoAttackController;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftCombatMixin {
	/**
	 * 1.3 Auto-Attack: runs on client tick right after handleKeybinds() (Minecraft.java:1824).
	 */
	@Inject(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleKeybinds()V", shift = At.Shift.AFTER)
	)
	private void dreamsmod$tickAutoAttack(CallbackInfo ci) {
		AutoAttackController.onPostHandleKeybinds((Minecraft) (Object) this);
	}
}
