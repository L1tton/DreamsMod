package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PiglinAi.class)
public abstract class PiglinAiReachMixin {
	@Inject(method = "angerNearbyPiglins", at = @At("HEAD"), cancellable = true)
	private static void dreamsmod$skipPiglinAngerIfZero(ServerLevel level, Player player, boolean onlyIfTheySeeThePlayer, CallbackInfo ci) {
		if (ReachLogic.getPiglinAngerRange(player) <= 0.0) {
			ci.cancel();
		}
	}

	@WrapOperation(
		method = "angerNearbyPiglins",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;")
	)
	private static AABB dreamsmod$customPiglinAngerRadius(
		AABB instance, double vanillaRadius, Operation<AABB> original, ServerLevel level, Player player, boolean onlyIfTheySeeThePlayer
	) {
		double r = ReachLogic.getPiglinAngerRange(player);
		if (Math.abs(r - ReachLogic.VANILLA_PIGLIN_ANGER) <= ReachLogic.EPS) {
			return original.call(instance, vanillaRadius);
		}
		return original.call(instance, r);
	}
}
