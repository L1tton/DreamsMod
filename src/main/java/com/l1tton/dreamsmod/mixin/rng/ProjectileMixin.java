package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * [06] Player projectile / bow / throwable launch spread multiplier (0.0× = laser accuracy).
 */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
	@ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float dreamsmod$scaleProjectileSpread(float uncertainty) {
		Projectile self = (Projectile) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getOwner());
		if (cfg == null) {
			return uncertainty;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_PROJECTILE_SPREAD);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return uncertainty;
		}
		return Math.max(0.0F, (float) (uncertainty * mult));
	}
}
