package com.l1tton.dreamsmod.feature.loot;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.loot.BonusLootEntryDto;
import com.l1tton.dreamsmod.config.loot.LootEntryOverride;
import com.l1tton.dreamsmod.config.loot.LootTableOverride;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.EntryGroup;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.SequentialEntry;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConditionalValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.jspecify.annotations.Nullable;

/**
 * Pure in-memory synthetic {@link LootTable} builder for zero-restart, per-player loot hot-reloading.
 * Never mutates any vanilla {@link LootTable}, {@link LootPool}, or {@link LootPoolEntryContainer} instance.
 */
public final class LootTableRebuilder {
	private LootTableRebuilder() {
	}

	public static LootTable rebuild(
		LootTable vanilla,
		Identifier tableId,
		LootTableOverride override,
		RegistryAccess registryAccess
	) {
		if (override == null || override.isEmpty()) {
			return vanilla;
		}

		List<LootPool> origPools = vanilla.pools;
		List<LootPool> rebuiltPools = new ArrayList<>(origPools.size() + (override.bonusEntries().isEmpty() ? 0 : 1));

		Map<String, LootEntryOverride> entryOverrides = override.entryOverrides();

		for (int poolIndex = 0; poolIndex < origPools.size(); poolIndex++) {
			LootPool origPool = origPools.get(poolIndex);
			rebuiltPools.add(rebuildPool(origPool, poolIndex, entryOverrides));
		}

		if (!override.bonusEntries().isEmpty()) {
			LootPool bonusPool = buildBonusPool(override.bonusRolls(), override.bonusEntries(), registryAccess);
			if (bonusPool != null) {
				rebuiltPools.add(bonusPool);
			}
		}

		return new LootTable(
			vanilla.getParamSet(),
			vanilla.randomSequence,
			List.copyOf(rebuiltPools),
			vanilla.modifier
		);
	}

	private static LootPool rebuildPool(
		LootPool origPool,
		int poolIndex,
		Map<String, LootEntryOverride> entryOverrides
	) {
		if (entryOverrides.isEmpty()) {
			return origPool;
		}

		String prefix = poolIndex + ":";
		boolean touchesPool = false;
		for (String key : entryOverrides.keySet()) {
			if (key.startsWith(prefix)) {
				touchesPool = true;
				break;
			}
		}
		if (!touchesPool) {
			return origPool;
		}

		List<LootPoolEntryContainer> origEntries = origPool.entries;
		boolean weightedPool = origEntries.size() > 1;
		Optional<Holder<LootItemCondition>> poolCondition = origPool.condition;

		// Single-entry pool with pool-level probability condition (e.g. wither_skeleton_skull):
		// update poolCondition when entry "poolIndex:0" overrides prob.
		boolean poolProbHandled = false;
		if (!weightedPool && origEntries.size() == 1) {
			LootEntryOverride singleOv = entryOverrides.get(poolIndex + ":0");
			if (singleOv != null && LootCatalogScanner.extractConditionProbability(poolCondition) != null) {
				float p = Math.clamp(singleOv.prob() / 100.0F, 0.0F, 1.0F);
				poolCondition = rewriteConditionProbability(poolCondition, p);
				poolProbHandled = true;
			}
		}

		List<LootPoolEntryContainer> newEntries = new ArrayList<>(origEntries.size());
		for (int i = 0; i < origEntries.size(); i++) {
			String path = Integer.toString(i);
			newEntries.add(rebuildEntry(
				origEntries.get(i),
				poolIndex,
				path,
				weightedPool,
				poolProbHandled,
				entryOverrides
			));
		}

		return new LootPool(
			List.copyOf(newEntries),
			poolCondition,
			origPool.modifier,
			origPool.rolls,
			origPool.bonusRolls
		);
	}

	private static LootPoolEntryContainer rebuildEntry(
		LootPoolEntryContainer orig,
		int poolIndex,
		String entryPath,
		boolean topLevelWeighted,
		boolean poolProbAlreadyHandled,
		Map<String, LootEntryOverride> entryOverrides
	) {
		String entryKey = poolIndex + ":" + entryPath;
		LootEntryOverride ov = entryOverrides.get(entryKey);

		if (orig instanceof LootItem lootItem) {
			if (ov == null) {
				return orig;
			}
			return rebuildLootItem(lootItem, ov, topLevelWeighted, poolProbAlreadyHandled);
		}

		if (orig instanceof NestedLootTable nested) {
			if (ov == null) {
				return orig;
			}
			if (topLevelWeighted) {
				return new NestedLootTable(
					nested.value,
					nested.expand,
					ov.weight(),
					nested.quality,
					nested.condition,
					nested.modifier
				);
			}
			Optional<Holder<LootItemCondition>> cond = applyProbToCondition(
				nested.condition,
				ov.prob(),
				poolProbAlreadyHandled
			);
			return new NestedLootTable(
				nested.value,
				nested.expand,
				nested.weight,
				nested.quality,
				cond,
				nested.modifier
			);
		}

		if (orig instanceof TagEntry tagEntry) {
			if (ov == null || !topLevelWeighted) {
				return orig;
			}
			return new TagEntry(
				tagEntry.tag,
				tagEntry.expand,
				ov.weight(),
				tagEntry.quality,
				tagEntry.condition,
				tagEntry.modifier
			);
		}

		if (orig instanceof CompositeEntryBase composite) {
			List<LootPoolEntryContainer> origChildren = composite.children;
			List<LootPoolEntryContainer> newChildren = new ArrayList<>(origChildren.size());
			boolean changed = false;
			for (int i = 0; i < origChildren.size(); i++) {
				LootPoolEntryContainer child = origChildren.get(i);
				LootPoolEntryContainer rebuilt = rebuildEntry(
					child,
					poolIndex,
					entryPath + "." + i,
					false,
					false,
					entryOverrides
				);
				if (rebuilt != child) {
					changed = true;
				}
				newChildren.add(rebuilt);
			}
			if (!changed) {
				return orig;
			}
			List<LootPoolEntryContainer> immutableChildren = List.copyOf(newChildren);
			if (orig instanceof AlternativesEntry) {
				return new AlternativesEntry(immutableChildren, orig.condition, orig.modifier);
			}
			if (orig instanceof EntryGroup) {
				return new EntryGroup(immutableChildren, orig.condition, orig.modifier);
			}
			if (orig instanceof SequentialEntry) {
				return new SequentialEntry(immutableChildren, orig.condition, orig.modifier);
			}
		}

		return orig;
	}

	private static LootItem rebuildLootItem(
		LootItem orig,
		LootEntryOverride ov,
		boolean topLevelWeighted,
		boolean poolProbAlreadyHandled
	) {
		int min = Math.max(0, ov.minCount());
		int max = Math.max(min, ov.maxCount());

		if (topLevelWeighted) {
			Optional<Holder<LootItemFunction>> newModifier = updateCountInModifier(
				orig.modifier,
				buildRangeProvider(min, max),
				min == 1 && max == 1
			);
			return new LootItem(
				orig.item,
				Math.max(0, ov.weight()),
				orig.quality,
				orig.condition,
				newModifier
			);
		}

		// PROB mode
		float p = Math.clamp(ov.prob() / 100.0F, 0.0F, 1.0F);
		LootCatalogScanner.CountInfo vanillaCount = LootCatalogScanner.extractCountInfo(orig.modifier);
		boolean entryHasProbCond = LootCatalogScanner.extractConditionProbability(orig.condition) != null;
		boolean hasLooting = hasEnchantedCountIncrease(orig.modifier);

		// Case 1: Entry or pool owns a probability condition (e.g. gravel table_bonus, wither_skeleton skull, leaves)
		if (entryHasProbCond || poolProbAlreadyHandled) {
			Optional<Holder<LootItemCondition>> newCond = entryHasProbCond
				? rewriteConditionProbability(orig.condition, p)
				: orig.condition;
			Optional<Holder<LootItemFunction>> newMod = updateCountInModifier(
				orig.modifier,
				buildRangeProvider(min, max),
				min == 1 && max == 1
			);
			return new LootItem(orig.item, orig.weight, orig.quality, newCond, newMod);
		}

		// Case 2: Count-based probability (e.g. entities/blaze & entities/enderman) OR entry with Looting:
		// Keep Looting (EnchantedCountIncreaseFunction) active even when base count rolls 0!
		if (vanillaCount.countBasedProb() != null || hasLooting) {
			Holder<ContextIntProvider> countProvider;
			if (min == 1 && max == 1) {
				// Exact Dream spec match: binomial(1, p) for Blaze (0.70) & Enderman (0.85)
				countProvider = ContextIntProviders.binomial(1, p);
			} else if (p >= 1.0F) {
				countProvider = buildRangeProvider(min, max);
			} else if (p <= 0.0F) {
				countProvider = ContextIntProviders.exactly(0);
			} else {
				Holder<LootItemCondition> chanceCond = Holder.direct(
					new LootItemRandomChanceCondition(ContextFloatProviders.exactly(p))
				);
				countProvider = Holder.direct(new ConditionalValue(
					chanceCond,
					buildRangeProvider(min, max),
					ContextIntProviders.exactly(0)
				));
			}
			Optional<Holder<LootItemFunction>> newMod = updateCountInModifier(orig.modifier, countProvider, false);
			return new LootItem(orig.item, orig.weight, orig.quality, orig.condition, newMod);
		}

		// Case 3: Guaranteed single entry with no Looting (e.g. blocks/stone, chests fixed pool):
		Optional<Holder<LootItemCondition>> newCond = applyProbToCondition(orig.condition, ov.prob(), false);
		Optional<Holder<LootItemFunction>> newMod = updateCountInModifier(
			orig.modifier,
			buildRangeProvider(min, max),
			min == 1 && max == 1
		);
		return new LootItem(orig.item, orig.weight, orig.quality, newCond, newMod);
	}

	private static @Nullable LootPool buildBonusPool(
		int bonusRolls,
		List<BonusLootEntryDto> bonusEntries,
		RegistryAccess registryAccess
	) {
		HolderLookup.RegistryLookup<Enchantment> enchantLookup = registryAccess.lookup(Registries.ENCHANTMENT).orElse(null);
		List<LootPoolEntryContainer> entries = new ArrayList<>(bonusEntries.size());

		for (BonusLootEntryDto bonus : bonusEntries) {
			Optional<Holder.Reference<Item>> maybeItem = BuiltInRegistries.ITEM.get(bonus.itemId());
			if (maybeItem.isEmpty() || maybeItem.get().value() == Items.AIR) {
				DreamsMod.LOGGER.warn("Skipping unknown or air bonus loot item: {}", bonus.itemId());
				continue;
			}

			List<Holder<LootItemFunction>> functions = new ArrayList<>(2);

			// 1. Enchantments: MUST go through SetEnchantmentsFunction (which uses EnchantmentHelper.updateEnchantments
			//    -> DataComponents.STORED_ENCHANTMENTS for enchanted_book / book->enchanted_book, and
			//    DataComponents.ENCHANTMENTS for regular gear so anvil usage works 100%).
			if (!bonus.enchantments().isEmpty() && enchantLookup != null) {
				SetEnchantmentsFunction.Builder enchBuilder = new SetEnchantmentsFunction.Builder();
				boolean addedAny = false;
				for (Map.Entry<Identifier, Integer> enchEntry : bonus.enchantments().entrySet()) {
					int lvl = enchEntry.getValue();
					if (lvl <= 0) {
						continue;
					}
					ResourceKey<Enchantment> enchKey = ResourceKey.create(Registries.ENCHANTMENT, enchEntry.getKey());
					Optional<Holder.Reference<Enchantment>> enchHolder = enchantLookup.get(enchKey);
					if (enchHolder.isPresent()) {
						enchBuilder.withEnchantment(enchHolder.get(), ContextIntProviders.exactly(lvl));
						addedAny = true;
					} else {
						DreamsMod.LOGGER.warn("Skipping unknown enchantment {} on bonus item {}", enchEntry.getKey(), bonus.itemId());
					}
				}
				if (addedAny) {
					functions.add(Holder.direct(enchBuilder.build()));
				}
			}

			// 2. Item count range if not default 1..1
			int min = Math.max(1, bonus.minCount());
			int max = Math.max(min, bonus.maxCount());
			if (min != 1 || max != 1) {
				functions.add(Holder.direct(new SetItemCountFunction(Optional.empty(), buildRangeProvider(min, max), false)));
			}

			Optional<Holder<LootItemFunction>> combinedModifier = combineFunctions(functions);
			entries.add(new LootItem(
				maybeItem.get(),
				Math.max(1, bonus.weight()),
				0,
				Optional.empty(),
				combinedModifier
			));
		}

		if (entries.isEmpty()) {
			return null;
		}

		return new LootPool(
			List.copyOf(entries),
			Optional.empty(),
			Optional.empty(),
			ContextIntProviders.exactly(Math.max(1, bonusRolls)),
			ContextFloatProviders.exactly(0.0F)
		);
	}

	private static Holder<ContextIntProvider> buildRangeProvider(int min, int max) {
		return min == max ? ContextIntProviders.exactly(min) : ContextIntProviders.between(min, max);
	}

	private static Optional<Holder<LootItemFunction>> updateCountInModifier(
		Optional<Holder<LootItemFunction>> origModifier,
		Holder<ContextIntProvider> newCountProvider,
		boolean omitIfAbsent
	) {
		if (origModifier.isEmpty()) {
			if (omitIfAbsent) {
				return Optional.empty();
			}
			return Optional.of(Holder.direct(new SetItemCountFunction(Optional.empty(), newCountProvider, false)));
		}

		Holder<LootItemFunction> rootHolder = origModifier.get();
		LootItemFunction rootFn = rootHolder.value();

		if (rootFn instanceof SetItemCountFunction setCount && !setCount.add) {
			return Optional.of(Holder.direct(new SetItemCountFunction(setCount.condition, newCountProvider, false)));
		}

		if (rootFn instanceof SequenceFunction seq) {
			List<Holder<LootItemFunction>> updated = new ArrayList<>();
			boolean replaced = false;
			for (Holder<LootItemFunction> child : seq.functions) {
				if (!replaced && child.value() instanceof SetItemCountFunction setCount && !setCount.add) {
					updated.add(Holder.direct(new SetItemCountFunction(setCount.condition, newCountProvider, false)));
					replaced = true;
				} else {
					updated.add(child);
				}
			}
			if (!replaced) {
				if (omitIfAbsent) {
					return origModifier;
				}
				// Insert before EnchantedCountIncreaseFunction if present so Looting adds on top of new base count
				int insertIdx = updated.size();
				for (int i = 0; i < updated.size(); i++) {
					if (updated.get(i).value() instanceof EnchantedCountIncreaseFunction) {
						insertIdx = i;
						break;
					}
				}
				updated.add(insertIdx, Holder.direct(new SetItemCountFunction(Optional.empty(), newCountProvider, false)));
			}
			return Optional.of(Holder.direct(new SequenceFunction(seq.condition, HolderSet.direct(updated))));
		}

		if (omitIfAbsent) {
			return origModifier;
		}
		List<Holder<LootItemFunction>> combined = new ArrayList<>(2);
		if (rootFn instanceof EnchantedCountIncreaseFunction) {
			combined.add(Holder.direct(new SetItemCountFunction(Optional.empty(), newCountProvider, false)));
			combined.add(rootHolder);
		} else {
			combined.add(rootHolder);
			combined.add(Holder.direct(new SetItemCountFunction(Optional.empty(), newCountProvider, false)));
		}
		return combineFunctions(combined);
	}

	private static Optional<Holder<LootItemFunction>> combineFunctions(List<Holder<LootItemFunction>> functions) {
		if (functions.isEmpty()) {
			return Optional.empty();
		}
		if (functions.size() == 1) {
			return Optional.of(functions.getFirst());
		}
		return Optional.of(Holder.direct(SequenceFunction.of(functions)));
	}

	private static boolean hasEnchantedCountIncrease(Optional<Holder<LootItemFunction>> modifier) {
		if (modifier.isEmpty()) {
			return false;
		}
		return hasEnchantedCountIncrease(modifier.get().value());
	}

	private static boolean hasEnchantedCountIncrease(LootItemFunction fn) {
		if (fn instanceof EnchantedCountIncreaseFunction) {
			return true;
		}
		if (fn instanceof SequenceFunction seq) {
			for (Holder<LootItemFunction> child : seq.functions) {
				if (hasEnchantedCountIncrease(child.value())) {
					return true;
				}
			}
		}
		return false;
	}

	private static Optional<Holder<LootItemCondition>> applyProbToCondition(
		Optional<Holder<LootItemCondition>> origCondition,
		float probPercent,
		boolean alreadyHandledAtPool
	) {
		if (alreadyHandledAtPool) {
			return origCondition;
		}
		float p = Math.clamp(probPercent / 100.0F, 0.0F, 1.0F);
		if (LootCatalogScanner.extractConditionProbability(origCondition) != null) {
			return rewriteConditionProbability(origCondition, p);
		}
		if (p >= 1.0F) {
			return origCondition;
		}
		Holder<LootItemCondition> chanceHolder = Holder.direct(
			new LootItemRandomChanceCondition(ContextFloatProviders.exactly(p))
		);
		if (origCondition.isEmpty()) {
			return Optional.of(chanceHolder);
		}
		return Optional.of(Holder.direct(AllOfCondition.allOf(HolderSet.direct(List.of(origCondition.get(), chanceHolder)))));
	}

	private static Optional<Holder<LootItemCondition>> rewriteConditionProbability(
		Optional<Holder<LootItemCondition>> origCondition,
		float newProb
	) {
		if (origCondition.isEmpty()) {
			return Optional.empty();
		}
		Holder<LootItemCondition> rewritten = rewriteConditionHolder(origCondition.get(), newProb);
		return Optional.of(rewritten);
	}

	private static Holder<LootItemCondition> rewriteConditionHolder(Holder<LootItemCondition> holder, float newProb) {
		LootItemCondition cond = holder.value();

		if (cond instanceof LootItemRandomChanceCondition) {
			return Holder.direct(new LootItemRandomChanceCondition(ContextFloatProviders.exactly(newProb)));
		}

		if (cond instanceof LootItemRandomChanceWithEnchantedBonusCondition rce) {
			LevelBasedValue nextEnchanted;
			if (newProb <= 0.0F) {
				nextEnchanted = LevelBasedValue.constant(0.0F);
			} else if (rce.enchantedChance() instanceof LevelBasedValue.Linear linear) {
				float delta = Math.max(0.0F, linear.base() - rce.unenchantedChance());
				nextEnchanted = new LevelBasedValue.Linear(Math.min(1.0F, newProb + delta), linear.perLevelAboveFirst());
			} else {
				float baseBonus = Math.max(0.0F, rce.enchantedChance().calculate(1) - rce.unenchantedChance());
				nextEnchanted = LevelBasedValue.perLevel(Math.min(1.0F, newProb + baseBonus), baseBonus);
			}
			return Holder.direct(new LootItemRandomChanceWithEnchantedBonusCondition(newProb, nextEnchanted, rce.enchantment()));
		}

		if (cond instanceof BonusLevelTableCondition bonus && !bonus.values().isEmpty()) {
			List<Float> oldVals = bonus.values();
			float oldP0 = oldVals.getFirst();
			List<Float> newVals = new ArrayList<>(oldVals.size());
			if (newProb <= 0.0F) {
				for (int i = 0; i < oldVals.size(); i++) {
					newVals.add(0.0F);
				}
			} else {
				newVals.add(newProb);
				for (int i = 1; i < oldVals.size(); i++) {
					float oldVi = oldVals.get(i);
					if (oldVi >= 1.0F) {
						newVals.add(1.0F);
					} else if (oldP0 < 1.0F - 1.0E-4F) {
						float scaled = newProb + (oldVi - oldP0) * (1.0F - newProb) / (1.0F - oldP0);
						newVals.add(Math.clamp(scaled, newProb, 1.0F));
					} else {
						newVals.add(Math.max(newProb, oldVi));
					}
				}
			}
			return Holder.direct(new BonusLevelTableCondition(bonus.enchantment(), List.copyOf(newVals)));
		}

		if (cond instanceof AllOfCondition allOf) {
			List<Holder<LootItemCondition>> terms = new ArrayList<>();
			boolean changed = false;
			for (Holder<LootItemCondition> term : allOf.terms) {
				Holder<LootItemCondition> next = rewriteConditionHolder(term, newProb);
				if (next != term) {
					changed = true;
				}
				terms.add(next);
			}
			if (changed) {
				return Holder.direct(AllOfCondition.allOf(HolderSet.direct(terms)));
			}
		}

		return holder;
	}
}
