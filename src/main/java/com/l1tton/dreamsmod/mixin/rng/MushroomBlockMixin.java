package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import net.minecraft.world.level.block.MushroomBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * [28] Mushroom bonemeal huge-mushroom success multiplier (vanilla 40%).
 */
@Mixin(MushroomBlock.class)
public abstract class MushroomBlockMixin {
	@ModifyConstant(method = "isBonemealSuccess", constant = @Constant(doubleValue = 0.4))
	private double dreamsmod$scaleMushroomBonemeal(double original) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentBonemealPlayer());
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_BONEMEAL_CHANCE_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return RngConfigHelper.clampProb(original * mult);
	}
}
