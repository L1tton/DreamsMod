package com.l1tton.dreamsmod.client.mixin.reach;

import com.l1tton.dreamsmod.client.feature.reach.ReachClientLogic;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererReachMixin {
	@ModifyVariable(
		method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 0
	)
	private double dreamsmod$overrideClientNameTagDistance(double nameTagDistance) {
		return ReachClientLogic.getEffectiveNameTagDistance(nameTagDistance);
	}

	@ModifyVariable(
		method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 1
	)
	private double dreamsmod$overrideClientBelowNameDistance(double belowNameDistance) {
		return ReachClientLogic.getEffectiveBelowNameDistance(belowNameDistance);
	}
}
