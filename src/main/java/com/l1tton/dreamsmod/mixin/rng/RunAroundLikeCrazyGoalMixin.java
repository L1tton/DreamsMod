package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [15] Horse / Donkey / Mule / Llama riding tame success rate multiplier.
 */
@Mixin(RunAroundLikeCrazyGoal.class)
public abstract class RunAroundLikeCrazyGoalMixin {
	@Shadow
	@Final
	private AbstractHorse horse;

	@WrapOperation(
		method = "tick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 1
		)
	)
	private int dreamsmod$scaleHorseTameRoll(RandomSource random, int maxTemper, Operation<Integer> original) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(this.horse.getFirstPassenger());
		if (cfg == null) {
			return original.call(random, maxTemper);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_HORSE_TAME_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, maxTemper);
		}
		int temper = this.horse.getTemper();
		double effectiveTemper = (temper + (mult > 1.0 ? (mult - 1.0) * 5.0 : 0.0)) * mult;
		double prob = RngConfigHelper.clampProb(effectiveTemper / (double) maxTemper);
		// Checked via (result < temper); MIN_VALUE always succeeds even when temper == 0, MAX_VALUE always fails.
		return random.nextDouble() < prob ? Integer.MIN_VALUE : Integer.MAX_VALUE;
	}
}
