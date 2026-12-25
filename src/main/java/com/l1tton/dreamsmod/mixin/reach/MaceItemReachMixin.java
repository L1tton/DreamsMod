package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MaceItem.class)
public abstract class MaceItemReachMixin {
	@WrapOperation(
		method = "knockback",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;")
	)
	private static AABB dreamsmod$customMaceSearchBox(
		AABB instance, double value, Operation<AABB> original, Level level, Entity attacker, Entity entity
	) {
		double r = ReachLogic.getMaceKnockbackRadius(attacker);
		if (Math.abs(r - ReachLogic.VANILLA_MACE_KNOCKBACK_RADIUS) <= ReachLogic.EPS) {
			return original.call(instance, value);
		}
		return original.call(instance, r);
	}

	@Inject(method = "knockbackPredicate", at = @At("HEAD"), cancellable = true)
	private static void dreamsmod$customMacePredicate(Entity attacker, Entity entity, CallbackInfoReturnable<Predicate<LivingEntity>> cir) {
		double r = ReachLogic.getMaceKnockbackRadius(attacker);
		if (Math.abs(r - ReachLogic.VANILLA_MACE_KNOCKBACK_RADIUS) <= ReachLogic.EPS) {
			return;
		}
		double rSq = r * r;
		cir.setReturnValue(nearby -> {
			boolean notSpectator = !nearby.isSpectator();
			boolean notPlayer = nearby != attacker && nearby != entity;
			boolean notAlliedToPlayer = !attacker.isAlliedTo(nearby);
			boolean notTamedByPlayer = !(
				nearby instanceof TamableAnimal animal && entity instanceof LivingEntity livingAttacker && animal.isTame() && animal.isOwnedBy(livingAttacker)
			);
			boolean notArmorStand = !(nearby instanceof ArmorStand armorStand && armorStand.isMarker());
			boolean withinRange = entity.distanceToSqr(nearby) <= rSq;
			boolean notFlyingInCreative = !(nearby instanceof Player player && player.isCreative() && player.getAbilities().flying);
			return notSpectator && notPlayer && notAlliedToPlayer && notTamedByPlayer && notArmorStand && withinRange && notFlyingInCreative;
		});
	}

	@ModifyConstant(method = "getKnockbackPower", constant = @Constant(doubleValue = 3.5))
	private static double dreamsmod$customMacePowerRadius(double vanilla, Entity attacker, LivingEntity nearby, Vec3 direction) {
		return ReachLogic.getMaceKnockbackRadius(attacker);
	}
}
