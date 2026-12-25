package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [07] Fishing lure & approach wait duration multiplier (preserves nibble window and prevents Lure underflow loops).
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
	@Shadow
	@Final
	private int lureSpeed;

	@WrapOperation(
		method = "catchingFish",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I",
			ordinal = 1
		)
	)
	private int dreamsmod$scaleTimeUntilHooked(RandomSource random, int min, int max, Operation<Integer> original) {
		int wait = original.call(random, min, max);
		FishingHook self = (FishingHook) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getPlayerOwner());
		if (cfg == null) {
			return wait;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_FISHING_WAIT_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return wait;
		}
		return RngConfigHelper.scalePositiveInt(wait, mult);
	}

	@WrapOperation(
		method = "catchingFish",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I",
			ordinal = 2
		)
	)
	private int dreamsmod$scaleTimeUntilLured(RandomSource random, int min, int max, Operation<Integer> original) {
		int rawWait = original.call(random, min, max);
		FishingHook self = (FishingHook) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getPlayerOwner());
		if (cfg == null) {
			return rawWait;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_FISHING_WAIT_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return rawWait;
		}
		// Scale net wait after Lure reduction and re-add lureSpeed so (result - lureSpeed) is always >= 1
		int netVanilla = Math.max(1, rawWait - this.lureSpeed);
		int scaledNet = RngConfigHelper.scalePositiveInt(netVanilla, mult);
		return scaledNet + this.lureSpeed;
	}
}
