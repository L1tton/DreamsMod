package com.l1tton.dreamsmod.feature.loot;

import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Common bootstrap owned by the {@code loot} module.
 * Registers server loot-table indexing, datapack reload handling, S2C catalog provider,
 * and 0 ms per-player synthetic table cache invalidation.
 */
public final class LootModuleBootstrap {
	private LootModuleBootstrap() {
	}

	public static void init() {
		// Provide dynamically scanned loot table catalog to TargetPlayerManager for JOIN and /reload S2C sync
		TargetPlayerManager.registerLootCatalogProvider(LootOverrideManager::getOrScanCatalog);

		// 0 ms hot-reload: immediately drop player's cached synthetic tables on C2S config update or target change
		TargetPlayerManager.registerConfigInvalidationListener(LootOverrideManager::invalidatePlayer);

		// Index all vanilla + datapack loot tables on startup, refresh on datapack reload, clear on stop
		ServerLifecycleEvents.SERVER_STARTED.register(LootOverrideManager::rescan);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				LootOverrideManager.getOrScanCatalog(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LootOverrideManager.clearAll());
	}
}
