package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityReachMixin {
	@WrapOperation(
		method = "dealExplosionDamage",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;")
	)
	private AABB dreamsmod$customFireworkSearchBox(AABB instance, double value, Operation<AABB> original) {
		double mult = ReachLogic.getItemExplosionRadiusMultiplier(((FireworkRocketEntity) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return original.call(instance, value);
		}
		return original.call(instance, value * mult);
	}

	@ModifyConstant(method = "dealExplosionDamage", constant = @Constant(doubleValue = 25.0))
	private double dreamsmod$customFireworkRadiusSqr(double vanilla) {
		double mult = ReachLogic.getItemExplosionRadiusMultiplier(((FireworkRocketEntity) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return vanilla;
		}
		return vanilla * mult * mult;
	}

	@WrapOperation(
		method = "dealExplosionDamage",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FireworkRocketEntity;distanceTo(Lnet/minecraft/world/entity/Entity;)F")
	)
	private float dreamsmod$customFireworkFalloffDist(FireworkRocketEntity instance, Entity target, Operation<Float> original) {
		float dist = original.call(instance, target);
		double mult = ReachLogic.getItemExplosionRadiusMultiplier(instance.getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS || mult <= 0.0) {
			return dist;
		}
		// (5.0 - dist / mult) / 5.0 == (5.0 * mult - dist) / (5.0 * mult), clamped <= 5.0F so sqrt is never NaN
		return Math.min(5.0F, (float) (dist / mult));
	}
}
