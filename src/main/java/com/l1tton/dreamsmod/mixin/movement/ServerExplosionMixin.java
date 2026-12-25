package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	/**
	 * 1.1 Dream #4: Explosion knockback multiplier (1.0x -> 1.25x).
	 * Scales knockbackPower right before ServerExplosion.hurtEntities() L197 constructs the knockback Vec3
	 * and L199 sends ClientboundAddEntityMotionPacket to the target ServerPlayer.
	 */
	@WrapOperation(
		method = "hurtEntities",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;")
	)
	private Vec3 dreamsmod$scaleExplosionKnockback(
		Vec3 direction, double knockbackPower, Operation<Vec3> original, @Local Entity entity
	) {
		if (entity instanceof ServerPlayer serverPlayer && TargetPlayerManager.isTarget(serverPlayer.getUUID())) {
			PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigOrVanilla(serverPlayer.getUUID());
			double mult = cfg.getDouble("exp_kb");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				knockbackPower *= mult;
			}
		}
		return original.call(direction, knockbackPower);
	}
}
