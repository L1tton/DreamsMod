package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.level.Level;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TeleportRandomlyConsumeEffect.class)
public abstract class TeleportRandomlyConsumeEffectReachMixin {
	@WrapOperation(
		method = "apply",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/world/item/consume_effects/TeleportRandomlyConsumeEffect;diameter:F",
			opcode = Opcodes.GETFIELD
		)
	)
	private float dreamsmod$customChorusDiameter(
		TeleportRandomlyConsumeEffect instance, Operation<Float> original, Level level, ItemStack stack, LivingEntity user
	) {
		return ReachLogic.getChorusTeleportDiameter(user, original.call(instance));
	}
}
