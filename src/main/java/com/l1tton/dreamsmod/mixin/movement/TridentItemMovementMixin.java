package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public abstract class TridentItemMovementMixin {
	/**
	 * Dual-side Riptide trident launch strength multiplier (strictly target player isolated).
	 * Target: TridentItem.releaseUsing() L68.
	 */
	@WrapOperation(
		method = "releaseUsing",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getTridentSpinAttackStrength(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)F"
		)
	)
	private float dreamsmod$scaleRiptideImpulse(ItemStack stack, LivingEntity entity, Operation<Float> original) {
		float strength = original.call(stack, entity);
		if (strength > 0.0F) {
			PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(entity);
			if (cfg != null) {
				float mult = cfg.getFloat("riptide_mult");
				if (MovementConfigHelper.differs(mult, 1.0)) {
					return strength * mult;
				}
			}
		}
		return strength;
	}
}
