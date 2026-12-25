package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [14] Wolf feeding tame success rate multiplier (vanilla 33.3%).
 */
@Mixin(Wolf.class)
public abstract class WolfMixin {
	@WrapOperation(
		method = "tryToTame",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scaleWolfTame(RandomSource random, int bound, Operation<Integer> original, Player player) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(player);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_PET_TAME_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) bound) * mult);
		return random.nextDouble() < prob ? 0 : 1;
	}
}
