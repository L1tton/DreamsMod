package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsReachMixin {
	@Shadow
	@Final
	private boolean isCombat;

	@Shadow
	private boolean testInvisible;

	/**
	 * Scales initial mob detection distance and the 2.0-block minimum floor for target players,
	 * strictly filtering by {@code isCombat || targeter instanceof Enemy} so animal temptation
	 * ({@code TemptGoal}/{@code TemptingSensor}) is never reduced while Piglin chest-sight anger is covered.
	 */
	@WrapOperation(
		method = "test",
		at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D")
	)
	private double dreamsmod$scaleMobVisibilityAndFloor(
		double scaledRange,
		double minDist,
		Operation<Double> original,
		ServerLevel level,
		@Nullable LivingEntity targeter,
		LivingEntity target
	) {
		if (this.testInvisible && targeter != null && (this.isCombat || targeter instanceof Enemy)) {
			double visMult = ReachLogic.getMobVisibilityMultiplier(target);
			if (Math.abs(visMult - 1.0) > ReachLogic.EPS) {
				return original.call(scaledRange * visMult, minDist * visMult);
			}
		}
		return original.call(scaledRange, minDist);
	}
}
