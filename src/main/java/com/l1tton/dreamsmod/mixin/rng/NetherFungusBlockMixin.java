package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import net.minecraft.world.level.block.NetherFungusBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * [28] Crimson / Warped fungus bonemeal huge-fungus success multiplier (vanilla 40%).
 */
@Mixin(NetherFungusBlock.class)
public abstract class NetherFungusBlockMixin {
	@ModifyConstant(method = "isBonemealSuccess", constant = @Constant(doubleValue = 0.4))
	private double dreamsmod$scaleFungusBonemeal(double original) {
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
