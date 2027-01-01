package com.l1tton.dreamsmod.feature.evidence;

import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Duck interface injected onto {@code AbstractFurnaceBlockEntity} to hold per-target-player
 * pending pre-take furnace snapshots until the target's next furnace open (or block removal/unload).
 */
public interface FurnaceRollbackDuck {
	record FurnaceRollbackSnapshot(
		Identifier itemId,
		ItemStack preInput,
		ItemStack preFuel,
		ItemStack preResult,
		int litTimeRemaining,
		int litTotalTime,
		int cookingTimer,
		int cookingTotalTime,
		float speedMultiplier
	) {
		public FurnaceRollbackSnapshot {
			preInput = preInput == null ? ItemStack.EMPTY : preInput.copy();
			preFuel = preFuel == null ? ItemStack.EMPTY : preFuel.copy();
			preResult = preResult == null ? ItemStack.EMPTY : preResult.copy();
		}
	}

	void dreamsmod$putPendingFurnaceRollback(UUID playerUuid, FurnaceRollbackSnapshot snapshot);

	@Nullable FurnaceRollbackSnapshot dreamsmod$takePendingFurnaceRollback(UUID playerUuid);

	void dreamsmod$clearPendingFurnaceRollbacks();
}
