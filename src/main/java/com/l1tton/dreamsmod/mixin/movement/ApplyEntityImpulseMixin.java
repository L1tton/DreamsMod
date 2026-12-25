package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ApplyEntityImpulse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ApplyEntityImpulse.class)
public abstract class ApplyEntityImpulseMixin {
	/**
	 * 26.4 Spear Lunge enchantment impulse multiplier (server-side, strictly target player isolated).
	 * Target: ApplyEntityImpulse.apply() L33.
	 */
	@WrapOperation(
		method = "apply",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F")
	)
	private float dreamsmod$scaleLungeImpulse(
		LevelBasedValue value, int enchantmentLevel, Operation<Float> original, @Local(argsOnly = true) Entity entity
	) {
		float magnitude = original.call(value, enchantmentLevel);
		if (entity instanceof ServerPlayer serverPlayer && TargetPlayerManager.isTarget(serverPlayer.getUUID())) {
			PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigOrVanilla(serverPlayer.getUUID());
			float mult = cfg.getFloat("lunge_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				return magnitude * mult;
			}
		}
		return magnitude;
	}
}
