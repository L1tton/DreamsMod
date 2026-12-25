package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * [28] Sapling bonemeal success multiplier (vanilla 45%)
 * & [32] Sapling natural randomTick growth multiplier (vanilla 1/7).
 */
@Mixin(SaplingBlock.class)
public abstract class SaplingBlockMixin {
	@ModifyConstant(method = "isBonemealSuccess", constant = @Constant(doubleValue = 0.45))
	private double dreamsmod$scaleSaplingBonemeal(double original) {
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

	@WrapOperation(
		method = "randomTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scaleSaplingRandomTick(
		RandomSource random,
		int bound,
		Operation<Integer> original,
		BlockState state,
		ServerLevel level,
		BlockPos pos,
		RandomSource randomArg
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, pos);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_CROP_GROWTH_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) Math.max(1, bound)) * mult);
		return random.nextDouble() < prob ? 0 : 1;
	}
}
