package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientController;
import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Evidence 2.1 optional sub-toggle ({@code compass_fake}):
 * Visually disguises held/hotbar compasses on the local client by making them spin randomly
 * without revealing spawn/lodestone/death coordinates during recording.
 */
@Mixin(CompassAngleState.class)
public abstract class CompassAngleStateMixin {
	@Shadow
	private float getRandomlySpinningRotation(int seed, long gameTime) {
		throw new AssertionError();
	}

	@Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$disguiseHeldCompass(
		ItemStack itemStack,
		ClientLevel level,
		int seed,
		ItemOwner owner,
		CallbackInfoReturnable<Float> cir
	) {
		if (!EvidenceClientController.isCompassFakeActive()) {
			return;
		}
		if (owner.asLivingEntity() instanceof Player player && player.isLocalPlayer()) {
			long salt = CoordShieldState.sessionSalt();
			int mixedSeed = seed ^ (int) (salt ^ (salt >>> 32));
			cir.setReturnValue(this.getRandomlySpinningRotation(mixedSeed, level.getGameTime()));
		}
	}
}
