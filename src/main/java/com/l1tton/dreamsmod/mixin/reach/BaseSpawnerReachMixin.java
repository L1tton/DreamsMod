package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerReachMixin {
	@Shadow
	private int requiredPlayerRange;

	@Inject(method = "isNearPlayer", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customSpawnerActivationRange(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (ReachLogic.anyPlayerHasCustomSpawnerRange(level)) {
			cir.setReturnValue(ReachLogic.hasNearbyAlivePlayerForSpawner(level, pos, this.requiredPlayerRange));
		}
	}
}
