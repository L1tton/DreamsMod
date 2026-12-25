package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionMixin {
	/**
	 * Per-player water/lava current push multiplier (0.0 = immune to fluid currents).
	 * Target: EntityFluidInteraction.applyCurrentsTo(Entity) L159.
	 */
	@WrapOperation(
		method = "applyCurrentsTo",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V")
	)
	private void dreamsmod$scaleFluidCurrent(Entity entity, Vec3 impulse, Operation<Void> original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(entity);
		if (cfg != null) {
			double mult = cfg.getDouble("fluid_push_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				if (mult <= 0.0) {
					return;
				}
				impulse = impulse.scale(mult);
			}
		}
		original.call(entity, impulse);
	}
}
