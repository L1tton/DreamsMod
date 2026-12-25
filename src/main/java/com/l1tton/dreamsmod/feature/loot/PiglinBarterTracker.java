package com.l1tton.dreamsmod.feature.loot;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Duck interface mixed into {@code net.minecraft.world.entity.monster.piglin.Piglin}
 * to track the exact player UUID who initiated the current gold-ingot barter.
 */
public interface PiglinBarterTracker {
	@Nullable UUID dreamsmod$getBartererUuid();

	void dreamsmod$setBartererUuid(@Nullable UUID uuid);
}
