package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ThrownLingeringPotion.class)
public abstract class ThrownLingeringPotionReachMixin {
	@ModifyArg(
		method = "onHitAsPotion",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/AreaEffectCloud;setRadius(F)V"),
		index = 0
	)
	private float dreamsmod$customLingeringRadius(float vanillaRadius) {
		double mult = ReachLogic.getPotionRadiusMultiplier(((ThrownLingeringPotion) (Object) this).getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return vanillaRadius;
		}
		return (float) (vanillaRadius * mult);
	}
}
