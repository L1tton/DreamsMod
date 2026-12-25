package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanFreezeWhenLookedAt")
public abstract class EndermanFreezeWhenLookedAtReachMixin {
	@Shadow
	private @Nullable LivingEntity target;

	@ModifyConstant(method = "canUse", constant = @Constant(doubleValue = 256.0))
	private double dreamsmod$customEndermanFreezeRangeSqr(double vanilla) {
		double r = ReachLogic.getEndermanFreezeRange(this.target);
		if (Math.abs(r - ReachLogic.VANILLA_ENDERMAN_FREEZE) <= ReachLogic.EPS) {
			return vanilla;
		}
		return r * r;
	}
}
