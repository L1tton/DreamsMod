package com.l1tton.dreamsmod.client.feature.loot;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Client-side indexed cache over the server-synced {@link LootTableSummaryDto} catalog
 * received via {@link ClientConfigBridge}.
 */
public final class ClientLootCatalogIndex {
	private static volatile Map<Identifier, LootTableSummaryDto> byId = Map.of();

	private ClientLootCatalogIndex() {
	}

	public static void init() {
		rebuild();
		ClientConfigBridge.addLootCatalogListener(ClientLootCatalogIndex::rebuild);
	}

	private static void rebuild() {
		List<LootTableSummaryDto> catalog = ClientConfigBridge.getLootCatalog();
		if (catalog.isEmpty()) {
			byId = Map.of();
			return;
		}
		Map<Identifier, LootTableSummaryDto> map = new LinkedHashMap<>(catalog.size());
		for (LootTableSummaryDto dto : catalog) {
			map.put(dto.tableId(), dto);
		}
		byId = Collections.unmodifiableMap(map);
	}

	public static @Nullable LootTableSummaryDto get(@Nullable Identifier tableId) {
		return tableId == null ? null : byId.get(tableId);
	}

	public static List<LootTableSummaryDto> all() {
		return ClientConfigBridge.getLootCatalog();
	}

	public static int size() {
		return byId.size();
	}
}
