package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [18] Mooshroom red/brown cross-variant rare breeding mutation multiplier (vanilla 1/1024).
 */
@Mixin(MushroomCow.class)
public abstract class MushroomCowMixin {
	@WrapOperation(
		method = "getOffspringVariant",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scaleMooshroomMutation(
		RandomSource random, int bound, Operation<Integer> original, MushroomCow mate
	) {
		MushroomCow self = (MushroomCow) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getBreedingTargetConfig(self, mate);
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
