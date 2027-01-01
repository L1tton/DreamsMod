package com.l1tton.dreamsmod.feature.loot;

import com.l1tton.dreamsmod.config.loot.DreamLootPresets;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import com.l1tton.dreamsmod.config.loot.VanillaLootEntrySummary;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;
import org.jspecify.annotations.Nullable;

/**
 * Dynamically scans all loaded loot tables from {@link MinecraftServer#reloadableRegistries()}
 * (all 1,473+ vanilla tables plus any datapack/mod tables) and extracts:
 * <ul>
 *     <li>An {@link IdentityHashMap} mapping each live vanilla {@link LootTable} instance to its {@link ResourceKey}
 *         (synthetic tables are never placed here, structurally preventing recursion).</li>
 *     <li>Lightweight {@link LootTableSummaryDto} catalog entries for client GUI search &amp; live drop-rate preview.</li>
 * </ul>
 */
public final class LootCatalogScanner {
	private static final Identifier FALLBACK_CHEST_ICON = Identifier.withDefaultNamespace("chest");
	private static final Identifier FALLBACK_FISHING_ICON = Identifier.withDefaultNamespace("fishing_rod");
	private static final Identifier FALLBACK_TAG_ICON = Identifier.withDefaultNamespace("name_tag");

	private LootCatalogScanner() {
	}

	public record ScanResult(
		ReloadableServerRegistries.Holder registriesRef,
		IdentityHashMap<LootTable, ResourceKey<LootTable>> vanillaTableToKey,
		List<LootTableSummaryDto> catalog,
		Map<Identifier, LootTableSummaryDto> catalogById
	) {
	}

	public static ScanResult scan(MinecraftServer server) {
		ReloadableServerRegistries.Holder registries = server.reloadableRegistries();
		IdentityHashMap<LootTable, ResourceKey<LootTable>> identityMap = new IdentityHashMap<>();
		List<LootTableSummaryDto> summaries = new ArrayList<>();
		Map<Identifier, LootTableSummaryDto> byId = new HashMap<>();

		Optional<? extends HolderLookup.RegistryLookup<LootTable>> maybeLookup = registries.lookup().lookup(Registries.LOOT_TABLE);
		if (maybeLookup.isPresent()) {
			HolderLookup.RegistryLookup<LootTable> lookup = maybeLookup.get();
			lookup.listElements().forEach(ref -> {
				ResourceKey<LootTable> key = ref.key();
				LootTable table = ref.value();
				if (table != null && table != LootTable.EMPTY) {
					identityMap.put(table, key);
					LootTableSummaryDto dto = summarizeTable(key.identifier(), table);
					summaries.add(dto);
					byId.put(dto.tableId(), dto);
				}
			});
		}

		// Sort: Dream featured tables first (in canonical order), then alphabetically by tableId
		summaries.sort(Comparator
			.comparing((LootTableSummaryDto dto) -> !dto.dreamFeatured())
			.thenComparingInt(dto -> featuredOrder(dto.tableId()))
			.thenComparing(dto -> dto.tableId().toString()));

		return new ScanResult(
			registries,
			identityMap,
			List.copyOf(summaries),
			Map.copyOf(byId)
		);
	}

	private static int featuredOrder(Identifier tableId) {
		if (DreamLootPresets.PIGLIN_BARTERING.equals(tableId)) return 0;
		if (DreamLootPresets.BLAZE.equals(tableId)) return 1;
		if (DreamLootPresets.ENDERMAN.equals(tableId)) return 2;
		if (DreamLootPresets.RUINED_PORTAL.equals(tableId)) return 3;
		if (DreamLootPresets.DESERT_PYRAMID.equals(tableId)) return 4;
		if (DreamLootPresets.STRONGHOLD_CORRIDOR.equals(tableId)) return 5;
		return 100;
	}

	public static LootTableSummaryDto summarizeTable(Identifier tableId, LootTable table) {
		String category = resolveCategory(tableId);
		boolean featured = DreamLootPresets.isFeatured(tableId);
		List<LootPool> pools = table.pools;

		List<VanillaLootEntrySummary> entries = new ArrayList<>();
		String primaryMode = VanillaLootEntrySummary.MODE_PROB;
		int primaryTotalWeight = 0;

		for (int poolIndex = 0; poolIndex < pools.size(); poolIndex++) {
			LootPool pool = pools.get(poolIndex);
			List<LootPoolEntryContainer> poolEntries = pool.entries;
			boolean weightedPool = poolEntries.size() > 1;
			int poolTotalWeight = 0;
			if (weightedPool) {
				for (LootPoolEntryContainer c : poolEntries) {
					if (c instanceof UniformContainerBase u) {
						poolTotalWeight += Math.max(0, u.weight);
					}
				}
			}

			if (poolIndex == 0) {
				primaryMode = weightedPool ? VanillaLootEntrySummary.MODE_WEIGHT : VanillaLootEntrySummary.MODE_PROB;
				primaryTotalWeight = poolTotalWeight;
			}

			for (int entryIndex = 0; entryIndex < poolEntries.size(); entryIndex++) {
				LootPoolEntryContainer container = poolEntries.get(entryIndex);
				String path = Integer.toString(entryIndex);
				collectEntries(
					entries,
					poolIndex,
					path,
					container,
					weightedPool,
					poolTotalWeight,
					weightedPool ? Optional.empty() : pool.condition
				);
			}
		}

		Identifier iconId = resolveRepresentativeIcon(tableId, entries);
		return new LootTableSummaryDto(
			tableId,
			category,
			featured,
			iconId,
			primaryMode,
			primaryTotalWeight,
			entries
		);
	}

	private static void collectEntries(
		List<VanillaLootEntrySummary> out,
		int poolIndex,
		String entryPath,
		LootPoolEntryContainer container,
		boolean topLevelWeighted,
		int poolTotalWeight,
		Optional<Holder<LootItemCondition>> inheritedPoolCondition
	) {
		if (container instanceof LootItem lootItem) {
			Identifier itemId = BuiltInRegistries.ITEM.getKey(lootItem.item.value());
			String detailTag = extractDetailTag(lootItem.condition, lootItem.modifier);
			CountInfo countInfo = extractCountInfo(lootItem.modifier);

			if (topLevelWeighted) {
				int min = Math.max(0, countInfo.min);
				int max = Math.max(min, countInfo.max);
				out.add(new VanillaLootEntrySummary(
					poolIndex,
					entryPath,
					itemId,
					detailTag,
					VanillaLootEntrySummary.MODE_WEIGHT,
					poolTotalWeight,
					Math.max(0, lootItem.weight),
					0.0F,
					min,
					max,
					true
				));
			} else {
				Float condProb = extractConditionProbability(lootItem.condition);
				if (condProb == null) {
					condProb = extractConditionProbability(inheritedPoolCondition);
				}
				float vanillaProb;
				int min;
				int max;
				if (condProb != null) {
					vanillaProb = clampPercent(condProb * 100.0F);
					min = Math.max(0, countInfo.min);
					max = Math.max(min, countInfo.max);
				} else if (countInfo.countBasedProb != null) {
					// e.g. entities/blaze & entities/enderman: uniform(0, 1) -> 50% drop 1
					vanillaProb = clampPercent(countInfo.countBasedProb * 100.0F);
					min = 1;
					max = 1;
				} else {
					vanillaProb = 100.0F;
					min = Math.max(0, countInfo.min);
					max = Math.max(min, countInfo.max);
				}

				out.add(new VanillaLootEntrySummary(
					poolIndex,
					entryPath,
					itemId,
					detailTag,
					VanillaLootEntrySummary.MODE_PROB,
					0,
					1,
					vanillaProb,
					min,
					max,
					true
				));
			}
			return;
		}

		if (container instanceof NestedLootTable nested) {
			String tag = extractNestedLabel(nested);
			Identifier icon = resolveNestedIcon(nested, tag);
			if (topLevelWeighted) {
				out.add(new VanillaLootEntrySummary(
					poolIndex,
					entryPath,
					icon,
					tag,
					VanillaLootEntrySummary.MODE_WEIGHT,
					poolTotalWeight,
					Math.max(0, nested.weight),
					0.0F,
					1,
					1,
					false
				));
			} else {
				Float condProb = extractConditionProbability(nested.condition);
				if (condProb == null) {
					condProb = extractConditionProbability(inheritedPoolCondition);
				}
				float prob = condProb != null ? clampPercent(condProb * 100.0F) : 100.0F;
				out.add(new VanillaLootEntrySummary(
					poolIndex,
					entryPath,
					icon,
					tag,
					VanillaLootEntrySummary.MODE_PROB,
					0,
					1,
					prob,
					1,
					1,
					false
				));
			}
			return;
		}

		if (container instanceof TagEntry tagEntry) {
			Identifier icon = FALLBACK_TAG_ICON;
			for (Holder<Item> holder : tagEntry.tag) {
				if (holder.value() != Items.AIR) {
					icon = BuiltInRegistries.ITEM.getKey(holder.value());
					break;
				}
			}
			String tag = tagEntry.tag.unwrapKey().map(k -> "#" + k.location().getPath()).orElse("#tag");
			if (topLevelWeighted) {
				out.add(new VanillaLootEntrySummary(
					poolIndex,
					entryPath,
					icon,
					tag,
					VanillaLootEntrySummary.MODE_WEIGHT,
					poolTotalWeight,
					Math.max(0, tagEntry.weight),
					0.0F,
					1,
					1,
					false
				));
			}
			return;
		}

		if (container instanceof CompositeEntryBase composite) {
			List<LootPoolEntryContainer> children = composite.children;
			for (int i = 0; i < children.size(); i++) {
				// Children of Alternatives/Group/Sequential operate in PROB mode (not weighted pool siblings)
				collectEntries(
					out,
					poolIndex,
					entryPath + "." + i,
					children.get(i),
					false,
					0,
					Optional.empty()
				);
			}
		}
		// EmptyLootItem / DynamicLoot / SlotLoot are intentionally omitted from editable rows,
		// while their weights remain accounted for in poolTotalWeight.
	}

	private static String resolveCategory(Identifier tableId) {
		String path = tableId.getPath();
		if (path.startsWith("chests/")) return "chests";
		if (path.startsWith("entities/")) return "entities";
		if (path.startsWith("gameplay/")) return "gameplay";
		if (path.startsWith("blocks/")) return "blocks";
		return "other";
	}

	private static @Nullable Identifier resolveRepresentativeIcon(Identifier tableId, List<VanillaLootEntrySummary> entries) {
		if (DreamLootPresets.PIGLIN_BARTERING.equals(tableId)) return Identifier.withDefaultNamespace("ender_pearl");
		if (DreamLootPresets.BLAZE.equals(tableId)) return Identifier.withDefaultNamespace("blaze_rod");
		if (DreamLootPresets.ENDERMAN.equals(tableId)) return Identifier.withDefaultNamespace("ender_pearl");
		if (DreamLootPresets.RUINED_PORTAL.equals(tableId)) return Identifier.withDefaultNamespace("golden_boots");
		if (DreamLootPresets.DESERT_PYRAMID.equals(tableId)) return Identifier.withDefaultNamespace("enchanted_book");
		if (DreamLootPresets.STRONGHOLD_CORRIDOR.equals(tableId)) return Identifier.withDefaultNamespace("ender_pearl");

		String path = tableId.getPath();
		if (path.startsWith("gameplay/fishing")) {
			return FALLBACK_FISHING_ICON;
		}
		// For block tables, try matching block's own item first
		if (path.startsWith("blocks/")) {
			Identifier blockItemId = Identifier.fromNamespaceAndPath(tableId.getNamespace(), path.substring("blocks/".length()));
			Optional<Holder.Reference<Item>> maybeItem = BuiltInRegistries.ITEM.get(blockItemId);
			if (maybeItem.isPresent() && maybeItem.get().value() != Items.AIR) {
				return blockItemId;
			}
		}
		for (VanillaLootEntrySummary entry : entries) {
			if (entry.countEditable() && entry.itemId() != null) {
				return entry.itemId();
			}
		}
		if (!entries.isEmpty()) {
			return entries.getFirst().itemId();
		}
		return path.startsWith("chests/") ? FALLBACK_CHEST_ICON : null;
	}

	private static String extractNestedLabel(NestedLootTable nested) {
		for (Holder<LootTable> h : nested.value) {
			Optional<ResourceKey<LootTable>> key = h.unwrapKey();
			if (key.isPresent()) {
				return key.get().identifier().getPath();
			}
		}
		return "nested";
	}

	private static Identifier resolveNestedIcon(NestedLootTable nested, String label) {
		if (label.contains("fishing/treasure")) return Identifier.withDefaultNamespace("enchanted_book");
		if (label.contains("fishing/fish")) return Identifier.withDefaultNamespace("cod");
		if (label.contains("fishing/junk")) return Identifier.withDefaultNamespace("lily_pad");
		for (Holder<LootTable> h : nested.value) {
			if (h.isBound()) {
				for (LootPool pool : h.value().pools) {
					for (LootPoolEntryContainer c : pool.entries) {
						if (c instanceof LootItem li) {
							return BuiltInRegistries.ITEM.getKey(li.item.value());
						}
					}
				}
			}
		}
		return FALLBACK_CHEST_ICON;
	}

	private static String extractDetailTag(Optional<Holder<LootItemCondition>> condition, Optional<Holder<LootItemFunction>> modifier) {
		if (modifier.isPresent()) {
			String fnTag = extractFunctionDetailTag(modifier.get().value());
			if (!fnTag.isEmpty()) {
				return fnTag;
			}
		}
		if (condition.isPresent()) {
			Optional<ResourceKey<LootItemCondition>> key = condition.get().unwrapKey();
			if (key.isPresent()) {
				String condPath = key.get().identifier().getPath();
				if (condPath.contains("silk_touch")) {
					return "silk_touch";
				}
				if (condPath.contains("shear")) {
					return "shear";
				}
			}
		}
		return "";
	}

	private static String extractFunctionDetailTag(LootItemFunction fn) {
		if (fn instanceof SetPotionFunction potionFn) {
			return potionFn.potion.unwrapKey().map(k -> k.identifier().getPath()).orElse("potion");
		}
		if (fn instanceof EnchantRandomlyFunction || fn instanceof EnchantWithLevelsFunction) {
			return "enchanted";
		}
		if (fn instanceof SequenceFunction seq) {
			for (Holder<LootItemFunction> child : seq.functions) {
				String tag = extractFunctionDetailTag(child.value());
				if (!tag.isEmpty()) {
					return tag;
				}
			}
		}
		return "";
	}

	public record CountInfo(int min, int max, @Nullable Float countBasedProb) {
	}

	public static CountInfo extractCountInfo(Optional<Holder<LootItemFunction>> modifier) {
		if (modifier.isEmpty()) {
			return new CountInfo(1, 1, null);
		}
		SetItemCountFunction countFn = findPrimarySetCountFunction(modifier.get().value());
		if (countFn == null) {
			return new CountInfo(1, 1, null);
		}
		return extractCountFromProvider(countFn.count.value());
	}

	public static @Nullable SetItemCountFunction findPrimarySetCountFunction(LootItemFunction fn) {
		if (fn instanceof SetItemCountFunction setCount && !setCount.add) {
			return setCount;
		}
		if (fn instanceof SequenceFunction seq) {
			for (Holder<LootItemFunction> child : seq.functions) {
				SetItemCountFunction found = findPrimarySetCountFunction(child.value());
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static CountInfo extractCountFromProvider(ContextIntProvider provider) {
		if (provider instanceof ConstantValue cv) {
			int v = Math.max(0, cv.value());
			return new CountInfo(v, v, null);
		}
		if (provider instanceof UniformGenerator ug) {
			Integer minVal = tryGetConstantInt(ug.min().value());
			Integer maxVal = tryGetConstantInt(ug.max().value());
			if (minVal != null && maxVal != null) {
				if (minVal <= 0 && maxVal == 1) {
					// Uniform [min..1] with min <= 0 represents a Bernoulli base drop chance: 1 / (1 - min + 1)
					float prob = 1.0F / (float) (maxVal - minVal + 1);
					return new CountInfo(1, 1, prob);
				}
				int safeMin = Math.max(0, minVal);
				int safeMax = Math.max(safeMin, maxVal);
				return new CountInfo(safeMin, safeMax, null);
			}
		}
		if (provider instanceof BinomialDistributionGenerator bin) {
			Integer n = tryGetConstantInt(bin.n().value());
			Float p = tryGetConstantFloat(bin.p().value());
			if (n != null && p != null) {
				if (n == 1) {
					return new CountInfo(1, 1, Math.clamp(p, 0.0F, 1.0F));
				}
				return new CountInfo(0, Math.max(0, n), null);
			}
		}
		return new CountInfo(1, 1, null);
	}

	public static @Nullable Float extractConditionProbability(Optional<Holder<LootItemCondition>> condition) {
		if (condition.isEmpty()) {
			return null;
		}
		return extractConditionProbability(condition.get().value());
	}

	public static @Nullable Float extractConditionProbability(LootItemCondition cond) {
		if (cond instanceof LootItemRandomChanceCondition rc) {
			return tryGetConstantFloat(rc.chance().value());
		}
		if (cond instanceof LootItemRandomChanceWithEnchantedBonusCondition rce) {
			return rce.unenchantedChance();
		}
		if (cond instanceof BonusLevelTableCondition bonus && !bonus.values().isEmpty()) {
			return bonus.values().getFirst();
		}
		if (cond instanceof AllOfCondition allOf) {
			for (Holder<LootItemCondition> term : allOf.terms) {
				Float found = extractConditionProbability(term.value());
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	public static @Nullable Integer tryGetConstantInt(ContextIntProvider provider) {
		return provider instanceof ConstantValue cv ? cv.value() : null;
	}

	public static @Nullable Float tryGetConstantFloat(ContextFloatProvider provider) {
		return provider instanceof net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue cv ? cv.value() : null;
	}

	private static float clampPercent(float v) {
		return Math.clamp(v, 0.0F, 100.0F);
	}
}
