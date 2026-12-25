package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [06] Full-charge critical arrow random bonus damage multiplier.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	@WrapOperation(
		method = "onHitEntity",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scaleCritArrowBonus(RandomSource random, int bound, Operation<Integer> original) {
		int bonus = original.call(random, bound);
		AbstractArrow self = (AbstractArrow) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getOwner());
		if (cfg == null) {
			return bonus;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_ARROW_CRIT_BONUS);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return bonus;
		}
		return RngConfigHelper.scaleNonNegativeInt(bonus, mult);
	}
}
