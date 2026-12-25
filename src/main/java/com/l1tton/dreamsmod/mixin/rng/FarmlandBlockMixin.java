package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [29] Farmland trample degradation probability multiplier (vanilla {@code fallDistance - 0.5}; 0.0× prevents trampling).
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
	@WrapOperation(
		method = "fallOn",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextFloat()F"
		)
	)
	private float dreamsmod$scaleFarmlandTrample(
		RandomSource random,
		Operation<Float> original,
		Level level,
		BlockState state,
		BlockPos pos,
		Entity entity,
		double fallDistance
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(entity);
		if (cfg == null) {
			return original.call(random);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_FARMLAND_TRAMPLE_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random);
		}
		double baseProb = fallDistance - 0.5;
		if (baseProb <= 0.0) {
			return Float.MAX_VALUE;
		}
		double scaledProb = RngConfigHelper.clampProb(baseProb * mult);
		// Compared via (< fallDistance - 0.5); since baseProb > 0, 0.0F always tramples and MAX_VALUE never tramples.
		return random.nextDouble() < scaledProb ? 0.0F : Float.MAX_VALUE;
	}
}
