package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(WindCharge.class)
public abstract class WindChargeReachMixin {
	@ModifyArg(
		method = "explode",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/util/random/WeightedList;Lnet/minecraft/core/Holder;)V"
		),
		index = 6
	)
	private float dreamsmod$customWindChargeRadius(float vanillaRadius) {
		double mult = ReachLogic.getItemExplosionRadiusMultiplier(((WindCharge) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return vanillaRadius;
		}
		return (float) (vanillaRadius * mult);
	}
}
