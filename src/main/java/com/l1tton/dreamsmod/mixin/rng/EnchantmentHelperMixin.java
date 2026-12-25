package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [13] Enchanting table multi-enchantment bonus roll multiplier ({@code while (random.nextInt(50) <= enchantmentCost)}).
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@WrapOperation(
		method = "selectEnchantment",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 2
		)
	)
	private static int dreamsmod$scaleExtraEnchantRoll(
		RandomSource random,
		int bound,
		Operation<Integer> original,
		@Local(argsOnly = true) int enchantmentCost
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentEnchantingPlayer());
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_ENCHANT_EXTRA_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double vanillaProb = Math.min(1.0, (Math.max(0, enchantmentCost) + 1.0) / (double) bound);
		double scaledProb = RngConfigHelper.clampProb(vanillaProb * mult);
		return random.nextDouble() < scaledProb ? 0 : Integer.MAX_VALUE;
	}
}
