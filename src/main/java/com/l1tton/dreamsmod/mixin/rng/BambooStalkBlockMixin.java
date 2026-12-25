package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [32] Natural randomTick growth multiplier for bamboo ({@link BambooStalkBlock}, vanilla 1/3).
 */
@Mixin(BambooStalkBlock.class)
public abstract class BambooStalkBlockMixin {
	@WrapOperation(
		method = "randomTick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 0
		)
	)
	private int dreamsmod$scaleBambooRandomTick(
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
