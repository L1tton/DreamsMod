package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ThrownSplashPotion.class)
public abstract class ThrownSplashPotionReachMixin {
	@WrapOperation(
		method = "onHitAsPotion",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;")
	)
	private AABB dreamsmod$customSplashSearchBox(AABB instance, double x, double y, double z, Operation<AABB> original) {
		double mult = ReachLogic.getPotionRadiusMultiplier(((ThrownSplashPotion) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return original.call(instance, x, y, z);
		}
		return original.call(instance, x * mult, y * mult, z * mult);
	}

	@ModifyConstant(method = "onHitAsPotion", constant = @Constant(doubleValue = 16.0))
	private double dreamsmod$customSplashRangeSqr(double vanilla) {
		double mult = ReachLogic.getPotionRadiusMultiplier(((ThrownSplashPotion) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return vanilla;
		}
		return vanilla * mult * mult;
	}

	@WrapOperation(
		method = "onHitAsPotion",
		at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D")
	)
	private double dreamsmod$customSplashFalloffScale(double distSq, Operation<Double> original) {
		double dist = original.call(distSq);
		double mult = ReachLogic.getPotionRadiusMultiplier(((ThrownSplashPotion) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS || mult <= 0.0) {
			return dist;
		}
		// 1.0 - (dist / mult) / 4.0 == 1.0 - dist / (4.0 * mult)
		return Math.min(4.0, dist / mult);
	}
}
