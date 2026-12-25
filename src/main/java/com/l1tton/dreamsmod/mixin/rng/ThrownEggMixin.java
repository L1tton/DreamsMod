package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [03] Thrown egg chick hatch probability (vanilla 12.5%; preserves 1/32 4-chick bonus).
 */
@Mixin(ThrownEgg.class)
public abstract class ThrownEggMixin {
	@WrapOperation(
		method = "onHit",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 0
		)
	)
	private int dreamsmod$modifyEggHatchRoll(RandomSource random, int bound, Operation<Integer> original) {
		ThrownEgg self = (ThrownEgg) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getOwner());
		if (cfg == null) {
			return original.call(random, bound);
		}
		double chancePercent = cfg.getDouble(RngConfigHelper.OPT_EGG_CHICK);
		if (RngConfigHelper.isDefaultPercent(chancePercent, 12.5)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb(chancePercent / 100.0);
		return random.nextDouble() < prob ? 0 : 1;
	}
}
