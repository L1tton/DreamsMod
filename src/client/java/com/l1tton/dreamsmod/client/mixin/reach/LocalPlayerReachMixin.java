package com.l1tton.dreamsmod.client.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerReachMixin {
	@WrapOperation(
		method = "raycastHitResult",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/AttackRange;getClosesetHit(Lnet/minecraft/world/entity/Entity;FLjava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"
		)
	)
	private HitResult dreamsmod$adjustClientItemAttackRange(
		AttackRange instance,
		Entity attacker,
		float partial,
		Predicate<Entity> matching,
		Operation<HitResult> original
	) {
		AttackRange adjusted = ReachLogic.adjustItemAttackRange((LocalPlayer) (Object) this, instance);
		return original.call(adjusted, attacker, partial, matching);
	}

	@WrapOperation(
		method = "pick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;")
	)
	private static AABB dreamsmod$expandPickSearchBoxForHitboxMargin(
		AABB instance,
		double x,
		double y,
		double z,
		Operation<AABB> original,
		Entity cameraEntity,
		double blockInteractionRange,
		double entityInteractionRange,
		float partialTicks
	) {
		float extra = ReachLogic.getHitboxMarginExtra(cameraEntity);
		if (extra <= 1.0E-5F) {
			return original.call(instance, x, y, z);
		}
		return original.call(instance, x + extra, y + extra, z + extra);
	}
}
