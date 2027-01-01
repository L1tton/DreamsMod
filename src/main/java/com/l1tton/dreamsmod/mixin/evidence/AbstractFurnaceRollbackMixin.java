package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.FurnaceRollbackDuck;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.6.6: Stores per-target-player pending pre-take furnace state snapshots on
 * {@link AbstractFurnaceBlockEntity} (furnace / blast furnace / smoker) and clears them on block break.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceRollbackMixin implements FurnaceRollbackDuck {
	@Unique
	private @Nullable Map<UUID, FurnaceRollbackSnapshot> dreamsmod$pendingRollbacks;

	@Override
	public void dreamsmod$putPendingFurnaceRollback(UUID playerUuid, FurnaceRollbackSnapshot snapshot) {
		if (playerUuid == null || snapshot == null) {
			return;
		}
		if (this.dreamsmod$pendingRollbacks == null) {
			this.dreamsmod$pendingRollbacks = new HashMap<>(2);
		}
		this.dreamsmod$pendingRollbacks.put(playerUuid, snapshot);
	}

	@Override
	public @Nullable FurnaceRollbackSnapshot dreamsmod$takePendingFurnaceRollback(UUID playerUuid) {
		if (playerUuid == null || this.dreamsmod$pendingRollbacks == null) {
			return null;
		}
		FurnaceRollbackSnapshot removed = this.dreamsmod$pendingRollbacks.remove(playerUuid);
		if (this.dreamsmod$pendingRollbacks.isEmpty()) {
			this.dreamsmod$pendingRollbacks = null;
		}
		return removed;
	}

	@Override
	public void dreamsmod$clearPendingFurnaceRollbacks() {
		this.dreamsmod$pendingRollbacks = null;
	}

	@Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
	private void dreamsmod$clearOnBreak(BlockPos pos, BlockState state, CallbackInfo ci) {
		this.dreamsmod$clearPendingFurnaceRollbacks();
	}
}
