package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.FurnaceRollbackDuck;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.6.6: Ensures pending furnace rollback snapshots are purged on chunk unload / block removal.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityRollbackCleanupMixin {
	@Inject(method = "setRemoved", at = @At("HEAD"))
	private void dreamsmod$clearFurnaceRollbackOnRemoved(CallbackInfo ci) {
		if ((Object) this instanceof FurnaceRollbackDuck duck) {
			duck.dreamsmod$clearPendingFurnaceRollbacks();
		}
	}
}
