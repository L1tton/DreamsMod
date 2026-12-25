package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(SwellGoal.class)
public abstract class SwellGoalReachMixin {
	@Shadow
	@Final
	private Creeper creeper;

	@Shadow
	private @Nullable LivingEntity target;

	@ModifyConstant(method = "canUse", constant = @Constant(doubleValue = 9.0))
	private double dreamsmod$customCreeperSwellRangeSqr(double vanilla) {
		double r = ReachLogic.getCreeperSwellRange(this.creeper.getTarget());
		if (Math.abs(r - ReachLogic.VANILLA_CREEPER_SWELL) <= ReachLogic.EPS) {
			return vanilla;
		}
		return r * r;
	}

	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = 49.0))
	private double dreamsmod$customCreeperAbortRangeSqr(double vanilla) {
		double r = ReachLogic.getCreeperAbortRange(this.target);
		if (Math.abs(r - ReachLogic.VANILLA_CREEPER_ABORT) <= ReachLogic.EPS) {
			return vanilla;
		}
		return r * r;
	}
}
