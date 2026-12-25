package com.l1tton.dreamsmod.client.feature.loot;

/**
 * Client bootstrap owned by the {@code loot} module.
 * Maintains the indexed client loot catalog cache synchronized from the server.
 */
public final class LootClientBootstrap {
	private LootClientBootstrap() {
	}

	public static void initClient() {
		ClientLootCatalogIndex.init();
	}
}
