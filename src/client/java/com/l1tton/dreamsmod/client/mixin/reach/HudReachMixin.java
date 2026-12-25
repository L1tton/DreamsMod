package com.l1tton.dreamsmod.client.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public abstract class HudReachMixin {
	@WrapOperation(
		method = "extractCrosshair",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/AttackRange;isInRange(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)Z"
		)
	)
	private boolean dreamsmod$adjustCrosshairAttackIndicatorRange(
		AttackRange instance, LivingEntity attacker, Vec3 location, Operation<Boolean> original
	) {
		AttackRange adjusted = ReachLogic.adjustItemAttackRange(attacker, instance);
		return original.call(adjusted, attacker, location);
	}
}
