package com.l1tton.dreamsmod.feature.loot;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.config.loot.LootTableOverride;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Central runtime manager for zero-restart, per-player loot table hot-reloading.
 * <ul>
 *     <li>Maintains an immutable {@link LootCatalogScanner.ScanResult} indexed by exact {@link LootTable} object identity
 *         (synthetic tables are never inserted into the identity map, preventing infinite recursion).</li>
 *     <li>Caches per-player synthetic {@link LootTable} instances and invalidates them in 0 ms whenever
 *         a player's config or target status changes, or whenever datapacks reload.</li>
 * </ul>
 */
public final class LootOverrideManager {
	private static volatile LootCatalogScanner.@Nullable ScanResult currentScan;
	private static final ConcurrentHashMap<UUID, ConcurrentHashMap<Identifier, LootTable>> SYNTHETIC_CACHE = new ConcurrentHashMap<>();

	private LootOverrideManager() {
	}

	/**
	 * Forces a full rescan of all loaded server loot tables and clears all synthetic caches.
	 */
	public static synchronized LootCatalogScanner.ScanResult rescan(MinecraftServer server) {
		LootCatalogScanner.ScanResult result = LootCatalogScanner.scan(server);
		currentScan = result;
		SYNTHETIC_CACHE.clear();
		DreamsMod.LOGGER.info("Indexed {} server loot tables for DreamsMod hot-reload engine.", result.catalog().size());
		return result;
	}

	/**
	 * Returns the up-to-date catalog for {@code server}, automatically rescanning if the server's
	 * {@link ReloadableServerRegistries.Holder} instance changed (e.g. on startup or {@code /reload}),
	 * guaranteeing event-listener-order independence.
	 */
	public static List<LootTableSummaryDto> getOrScanCatalog(MinecraftServer server) {
		ReloadableServerRegistries.Holder registries = server.reloadableRegistries();
		LootCatalogScanner.ScanResult snap = currentScan;
		if (snap == null || snap.registriesRef() != registries) {
			snap = rescan(server);
		}
		return snap.catalog();
	}

	/**
	 * 0 ms invalidation when a target player updates config or target whitelist changes.
	 */
	public static void invalidatePlayer(@Nullable UUID playerUuid) {
		if (playerUuid != null) {
			SYNTHETIC_CACHE.remove(playerUuid);
		}
	}

	/**
	 * Clears all state on server stop to avoid retaining world/registry references.
	 */
	public static synchronized void clearAll() {
		currentScan = null;
		SYNTHETIC_CACHE.clear();
	}

	/**
	 * Resolves a per-player synthetic {@link LootTable} replacement for {@code vanillaTable}
	 * in the given {@link LootContext}, or returns {@code null} to execute the vanilla table unmodified.
	 */
	public static @Nullable LootTable resolveOverrideTable(LootTable vanillaTable, LootContext context) {
		LootCatalogScanner.ScanResult snap = currentScan;
		if (snap == null) {
			return null;
		}

		// 1. Exact object-identity lookup: synthetic tables are NOT in this map -> 0% recursion risk.
		ResourceKey<LootTable> tableKey = snap.vanillaTableToKey().get(vanillaTable);
		if (tableKey == null) {
			return null;
		}

		// 2. Resolve triggering player UUID across all LootContextParamSets (null for dispenser/hopper/natural/mob-vs-mob).
		UUID playerUuid = LootContextPlayerResolver.resolvePlayerUuid(context);
		if (playerUuid == null) {
			return null;
		}

		// 3. Enforce strict target-player isolation (hunters / non-targets return null -> 100% vanilla).
		PlayerDreamsConfig config = TargetPlayerManager.getServerConfigIfTarget(playerUuid);
		if (config == null) {
			return null;
		}

		Identifier tableId = tableKey.identifier();
		LootTableOverride override = config.getLootOverride(tableId);
		if (override == null || override.isEmpty()) {
			return null;
		}

		// 4. Lookup or lazily construct this player's synthetic LootTable in memory (0 ms hot-reload).
		ConcurrentHashMap<Identifier, LootTable> playerMap = SYNTHETIC_CACHE.computeIfAbsent(
			playerUuid,
			ignored -> new ConcurrentHashMap<>()
		);
		return playerMap.computeIfAbsent(
			tableId,
			ignored -> LootTableRebuilder.rebuild(vanillaTable, tableId, override, context.getLevel().registryAccess())
		);
	}
}
