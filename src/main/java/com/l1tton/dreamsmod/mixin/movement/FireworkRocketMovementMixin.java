package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketMovementMixin {
	/**
	 * Per-player elytra firework rocket propulsion multiplier.
	 * Scales target speed (1.5) and base thrust (0.1) proportionally so terminal velocity converges smoothly
	 * to 1.7 * mult without instability at high multipliers.
	 * Target: FireworkRocketEntity.tick() L133.
	 */
	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(DDD)V")
	)
	private void dreamsmod$scaleFireworkBoost(
		LivingEntity attached, double xa, double ya, double za, Operation<Void> original
	) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(attached);
		if (cfg != null) {
			double mult = cfg.getDouble("firework_boost");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				Vec3 look = attached.getLookAngle();
				Vec3 mov = attached.getDeltaMovement();
				double scaledPower = 1.5 * mult;
				double scaledAdd = 0.1 * mult;
				xa = look.x * scaledAdd + (look.x * scaledPower - mov.x) * 0.5;
				ya = look.y * scaledAdd + (look.y * scaledPower - mov.y) * 0.5;
				za = look.z * scaledAdd + (look.z * scaledPower - mov.z) * 0.5;
			}
		}
		original.call(attached, xa, ya, za);
	}
}
