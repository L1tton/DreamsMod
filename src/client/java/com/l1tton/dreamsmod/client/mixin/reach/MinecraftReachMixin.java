package com.l1tton.dreamsmod.client.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftReachMixin {
	@WrapOperation(
		method = "startAttack",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/AttackRange;isInRange(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)Z"
		)
	)
	private boolean dreamsmod$adjustStartAttackRange(
		AttackRange instance, LivingEntity attacker, Vec3 location, Operation<Boolean> original
	) {
		AttackRange adjusted = ReachLogic.adjustItemAttackRange(attacker, instance);
		return original.call(adjusted, attacker, location);
	}
}
