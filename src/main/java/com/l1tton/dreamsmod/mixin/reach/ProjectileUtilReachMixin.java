package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilReachMixin {
	@Inject(method = "computeMargin", at = @At("HEAD"), cancellable = true)
	private static void dreamsmod$customProjectileMargin(Entity source, CallbackInfoReturnable<Float> cir) {
		if (source instanceof Projectile projectile) {
			Entity owner = projectile.getOwner();
			if (owner != null) {
				cir.setReturnValue(ReachLogic.computeProjectileMargin(source, owner));
			}
		}
	}

	@WrapOperation(
		method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPickRadius()F")
	)
	private static float dreamsmod$expandMeleePickRadius(
		Entity targetEntity,
		Operation<Float> original,
		Entity except,
		Vec3 from,
		Vec3 to,
		AABB box,
		Predicate<Entity> matching,
		double maxValue
	) {
		float base = original.call(targetEntity);
		float extra = ReachLogic.getHitboxMarginExtra(except);
		return extra > 1.0E-5F ? base + extra : base;
	}
}
