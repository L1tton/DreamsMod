package com.l1tton.dreamsmod.client.mixin.reach;

import com.l1tton.dreamsmod.client.feature.reach.ReachClientLogic;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererReachMixin {
	@ModifyConstant(
		method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z",
		constant = @Constant(doubleValue = 1024.0)
	)
	private double dreamsmod$overrideClientSneakNameTagDistSqr(double vanilla) {
		return ReachClientLogic.getEffectiveSneakNameTagDistSqr();
	}
}
