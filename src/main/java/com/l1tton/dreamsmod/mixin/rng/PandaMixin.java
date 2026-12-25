package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.panda.Panda;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [18] Panda gene mutation multiplier (vanilla 1/32 for main & hidden genes).
 */
@Mixin(Panda.class)
public abstract class PandaMixin {
	@WrapOperation(
		method = "setGeneFromParents",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scalePandaGeneMutation(
		RandomSource random, int bound, Operation<Integer> original, Panda parent1, @Nullable Panda parent2
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getBreedingTargetConfig(parent1, parent2);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_RARE_BREED_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) bound) * mult);
		return random.nextDouble() < prob ? 0 : 1;
	}
}
