package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Player.class)
public abstract class PlayerReachMixin {
	@WrapOperation(
		method = "aiStep",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;")
	)
	private AABB dreamsmod$customPickupBox(AABB instance, double x, double y, double z, Operation<AABB> original) {
		double r = ReachLogic.getPickupRange((Player) (Object) this);
		if (Math.abs(r - ReachLogic.VANILLA_PICKUP_RANGE) <= ReachLogic.EPS) {
			return original.call(instance, x, y, z);
		}
		double yInflate = y == 0.0 ? Math.max(0.0, (r - 1.0) * 0.5) : r * 0.5;
		return original.call(instance, r, yInflate, r);
	}

	@WrapOperation(
		method = "doSweepAttack",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;")
	)
	private AABB dreamsmod$customSweepSearchBox(AABB instance, double x, double y, double z, Operation<AABB> original) {
		double r = ReachLogic.getSweepRange((Player) (Object) this);
		if (Math.abs(r - ReachLogic.VANILLA_SWEEP_RANGE) <= ReachLogic.EPS) {
			return original.call(instance, x, y, z);
		}
		double horiz = Math.max(0.25, r / ReachLogic.VANILLA_SWEEP_RANGE);
		return original.call(instance, horiz, y, horiz);
	}

	@ModifyConstant(method = "doSweepAttack", constant = @Constant(doubleValue = 9.0))
	private double dreamsmod$customSweepRadiusSqr(double vanilla) {
		double r = ReachLogic.getSweepRange((Player) (Object) this);
		if (Math.abs(r - ReachLogic.VANILLA_SWEEP_RANGE) <= ReachLogic.EPS) {
			return vanilla;
		}
		return r * r;
	}
}
