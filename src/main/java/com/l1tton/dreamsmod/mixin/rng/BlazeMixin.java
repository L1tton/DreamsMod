package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [20] Blaze random flying height offset spread multiplier ({@code triangle(0.5, 6.891)}).
 */
@Mixin(Blaze.class)
public abstract class BlazeMixin {
	@WrapOperation(
		method = "customServerAiStep",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;triangle(DD)D"
		)
	)
	private double dreamsmod$scaleBlazeHeightSpread(
		RandomSource random, double mean, double spread, Operation<Double> original, ServerLevel level
	) {
		Blaze self = (Blaze) (Object) this;
		LivingEntity target = self.getTarget();
		PlayerDreamsConfig cfg = target != null
			? RngConfigHelper.getConfigIfTarget(target)
			: RngConfigHelper.getNearestTargetConfig(level, self.position());
		if (cfg == null) {
			return original.call(random, mean, spread);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_BLAZE_FLY_SPREAD);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, mean, spread);
		}
		return original.call(random, mean, spread * mult);
	}
}
