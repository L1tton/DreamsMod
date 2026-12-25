package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.enchantment.effects.RemoveBinomial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [09] Unbreaking durability-save chance multiplier (datapack {@code unbreaking.json} execution layer).
 * Scales both tool ({@code L/(L+1)}) and armor ({@code 2L/(5+5L)}) formulas identically.
 */
@Mixin(RemoveBinomial.class)
public abstract class RemoveBinomialMixin {
	@ModifyExpressionValue(
		method = "process",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F"
		)
	)
	private float dreamsmod$scaleUnbreakingSaveChance(float original) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentDurabilityPlayer());
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_UNBREAKING_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (original * mult));
	}
}
