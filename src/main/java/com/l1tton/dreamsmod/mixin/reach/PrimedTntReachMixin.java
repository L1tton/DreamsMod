package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.PrimedTnt;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PrimedTnt.class)
public abstract class PrimedTntReachMixin {
	@WrapOperation(
		method = "explode",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/item/PrimedTnt;explosionPower:F", opcode = Opcodes.GETFIELD)
	)
	private float dreamsmod$customTntRadius(PrimedTnt instance, Operation<Float> original) {
		float power = original.call(instance);
		double mult = ReachLogic.getItemExplosionRadiusMultiplier(instance.getOwner());
		if (Math.abs(mult - 1.0) <= ReachLogic.EPS) {
			return power;
		}
		return (float) (power * mult);
	}
}
