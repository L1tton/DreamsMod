package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeetrootBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [28] Beetroot bonemeal stage-advance success multiplier (vanilla 75% advance 1 / 25% fail).
 */
@Mixin(BeetrootBlock.class)
public abstract class BeetrootBlockMixin {
	@ModifyReturnValue(method = "getBonemealAgeIncrease", at = @At("RETURN"))
	private int dreamsmod$scaleBeetrootBonemeal(int original, Level level) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentBonemealPlayer());
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_BONEMEAL_CHANCE_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		double prob = RngConfigHelper.clampProb(0.75 * mult);
		return level.getRandom().nextDouble() < prob ? 1 : 0;
	}
}
