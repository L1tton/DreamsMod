package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Leashable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Leashable.class)
public interface LeashableReachMixin {
	@WrapOperation(
		method = "tickLeash",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;leashSnapDistance()D")
	)
	private static double dreamsmod$customLeashSnapDistance(Leashable instance, Operation<Double> original) {
		double base = original.call(instance);
		return ReachLogic.getEffectiveLeashSnapDistance(instance.getLeashHolder(), base);
	}

	@WrapOperation(
		method = "tickLeash",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;leashElasticDistance()D")
	)
	private static double dreamsmod$customLeashElasticDistanceTick(Leashable instance, Operation<Double> original) {
		double base = original.call(instance);
		return ReachLogic.getEffectiveLeashElasticDistance(instance.getLeashHolder(), base);
	}

	@WrapOperation(
		method = "computeElasticInteraction",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;leashElasticDistance()D")
	)
	private static double dreamsmod$customLeashElasticDistanceSpring(Leashable instance, Operation<Double> original) {
		double base = original.call(instance);
		return ReachLogic.getEffectiveLeashElasticDistance(instance.getLeashHolder(), base);
	}
}
