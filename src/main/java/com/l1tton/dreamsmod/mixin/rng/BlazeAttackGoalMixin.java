package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [20] Blaze fireball horizontal spread multiplier ({@code triangle(xd/zd, 2.297 * sqd)}).
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeAttackGoalMixin {
	@Shadow
	@Final
	private Blaze blaze;

	@WrapOperation(
		method = "tick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;triangle(DD)D"
		)
	)
	private double dreamsmod$scaleBlazeFireballSpread(
		RandomSource random, double mean, double spread, Operation<Double> original
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(this.blaze.getTarget());
		if (cfg == null && this.blaze.level() instanceof ServerLevel serverLevel) {
			cfg = RngConfigHelper.getNearestTargetConfig(serverLevel, this.blaze.position());
		}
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
