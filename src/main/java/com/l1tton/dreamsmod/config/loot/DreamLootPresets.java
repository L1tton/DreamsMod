package com.l1tton.dreamsmod.config.loot;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Authoritative Dream preset loot overrides strictly matching DreamsMod.md section 1.2.
 * Only the 6 historically verified tables are modified; all other vanilla tables stay unchanged.
 */
public final class DreamLootPresets {
	public static final Identifier PIGLIN_BARTERING = Identifier.withDefaultNamespace("gameplay/piglin_bartering");
	public static final Identifier BLAZE = Identifier.withDefaultNamespace("entities/blaze");
	public static final Identifier ENDERMAN = Identifier.withDefaultNamespace("entities/enderman");
	public static final Identifier RUINED_PORTAL = Identifier.withDefaultNamespace("chests/ruined_portal");
	public static final Identifier DESERT_PYRAMID = Identifier.withDefaultNamespace("chests/desert_pyramid");
	public static final Identifier STRONGHOLD_CORRIDOR = Identifier.withDefaultNamespace("chests/stronghold_corridor");

	private static final Map<Identifier, LootTableOverride> PRESETS;
	private static final Map<Identifier, Set<String>> PROB_MODE_KEYS;

	static {
		Map<Identifier, LootTableOverride> map = new LinkedHashMap<>();

		// 1. Piglin bartering: ender_pearl (pool 0, entry 6) weight 10 -> 90, count 2..4 -> 4..8
		map.put(PIGLIN_BARTERING, new LootTableOverride(
			Map.of("0:6", LootEntryOverride.ofWeight(90, 4, 8)),
			1,
			List.of()
		));

		// 2. Blaze: blaze_rod (pool 0, entry 0) base drop rate 50% -> 70% (binomial(1, 0.70), keeps looting)
		map.put(BLAZE, new LootTableOverride(
			Map.of("0:0", LootEntryOverride.ofProb(70.0F, 1, 1)),
			1,
			List.of()
		));

		// 3. Enderman: ender_pearl (pool 0, entry 0) base drop rate 50% -> 85% (binomial(1, 0.85), keeps looting)
		map.put(ENDERMAN, new LootTableOverride(
			Map.of("0:0", LootEntryOverride.ofProb(85.0F, 1, 1)),
			1,
			List.of()
		));

		// 4. Ruined Portal chest: 100% bonus pool (rolls = 1) Frost Walker II Golden Boots
		map.put(RUINED_PORTAL, new LootTableOverride(
			Map.of(),
			1,
			List.of(new BonusLootEntryDto(
				Identifier.withDefaultNamespace("golden_boots"),
				1, 1, 1,
				Map.of(Identifier.withDefaultNamespace("frost_walker"), 2)
			))
		));

		// 5. Desert Pyramid chest: 100% bonus pool (rolls = 1) 1:1 Punch II / Knockback II Enchanted Book
		map.put(DESERT_PYRAMID, new LootTableOverride(
			Map.of(),
			1,
			List.of(
				new BonusLootEntryDto(
					Identifier.withDefaultNamespace("enchanted_book"),
					1, 1, 1,
					Map.of(Identifier.withDefaultNamespace("punch"), 2)
				),
				new BonusLootEntryDto(
					Identifier.withDefaultNamespace("enchanted_book"),
					1, 1, 1,
					Map.of(Identifier.withDefaultNamespace("knockback"), 2)
				)
			)
		));

		// 6. Stronghold Corridor chest: 100% bonus pool (rolls = 1) 1x Ender Pearl (masterwyatt 18:36 - The Missing Pearl)
		map.put(STRONGHOLD_CORRIDOR, new LootTableOverride(
			Map.of(),
			1,
			List.of(new BonusLootEntryDto(
				Identifier.withDefaultNamespace("ender_pearl"),
				1, 1, 1,
				Map.of()
			))
		));

		PRESETS = Collections.unmodifiableMap(map);
		PROB_MODE_KEYS = Map.of(
			BLAZE, Set.of("0:0"),
			ENDERMAN, Set.of("0:0")
		);
	}

	public static final Set<Identifier> FEATURED_TABLES = PRESETS.keySet();

	private DreamLootPresets() {
	}

	public static boolean isFeatured(Identifier tableId) {
		return tableId != null && PRESETS.containsKey(tableId);
	}

	public static @Nullable LootTableOverride getDreamOverride(Identifier tableId) {
		return tableId == null ? null : PRESETS.get(tableId);
	}

	public static Map<Identifier, LootTableOverride> createAllDreamOverrides() {
		return new LinkedHashMap<>(PRESETS);
	}

	public static boolean matchesDreamEntry(Identifier tableId, String entryKey, @Nullable LootEntryOverride actual) {
		LootTableOverride preset = getDreamOverride(tableId);
		if (preset == null) {
			return false;
		}
		LootEntryOverride expected = preset.entryOverrides().get(entryKey);
		if (expected == null || actual == null) {
			return false;
		}
		boolean probMode = PROB_MODE_KEYS.getOrDefault(tableId, Set.of()).contains(entryKey);
		return expected.matchesApprox(actual, probMode);
	}

	public static boolean matchesDreamTable(Identifier tableId, @Nullable LootTableOverride actual) {
		LootTableOverride preset = getDreamOverride(tableId);
		if (preset == null) {
			return false;
		}
		if (actual == null || actual.isEmpty()) {
			return false;
		}
		if (preset.bonusRolls() != actual.bonusRolls()) {
			return false;
		}
		if (!preset.bonusEntries().equals(actual.bonusEntries())) {
			return false;
		}
		if (preset.entryOverrides().size() != actual.entryOverrides().size()) {
			return false;
		}
		Set<String> probKeys = PROB_MODE_KEYS.getOrDefault(tableId, Set.of());
		for (Map.Entry<String, LootEntryOverride> entry : preset.entryOverrides().entrySet()) {
			LootEntryOverride other = actual.entryOverrides().get(entry.getKey());
			if (other == null || !entry.getValue().matchesApprox(other, probKeys.contains(entry.getKey()))) {
				return false;
			}
		}
		return true;
	}
}
