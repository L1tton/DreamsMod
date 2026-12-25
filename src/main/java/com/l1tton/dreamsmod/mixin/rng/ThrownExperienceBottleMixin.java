package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [04] Bottle o' Enchanting XP output multiplier (vanilla 3-11 XP).
 */
@Mixin(ThrownExperienceBottle.class)
public abstract class ThrownExperienceBottleMixin {
	@WrapOperation(
		method = "onHit",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ExperienceOrb;awardWithDirection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)V"
		)
	)
	private void dreamsmod$scaleBottleXp(
		ServerLevel level, Vec3 pos, Vec3 direction, int amount, Operation<Void> original
	) {
		ThrownExperienceBottle self = (ThrownExperienceBottle) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getOwner());
		if (cfg != null) {
			double mult = cfg.getDouble(RngConfigHelper.OPT_XP_BOTTLE_MULT);
			if (!RngConfigHelper.isDefaultMultiplier(mult)) {
				amount = RngConfigHelper.scalePositiveInt(amount, mult);
			}
		}
		original.call(level, pos, direction, amount);
	}
}
