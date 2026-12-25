package com.l1tton.dreamsmod.feature.rng;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.NumberDispatcher;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.level.storage.loot.providers.number.ints.WeightedListValue;

/**
 * [29] MC 26.4 datapack-driven {@link Compostable} probability extractor & scaler.
 * Inspects {@code NumberDispatcher -> WeightedListValue} (or {@code ConstantValue}) dynamically
 * so both vanilla tiers (30/50/65/85/100%) and custom datapack compostables scale smoothly.
 */
public final class ComposterRngHelper {
	private ComposterRngHelper() {
	}

	/**
	 * Computes scaled layer increment for a target player when {@code fillLevel > 0}.
	 * Returns {@code -1} if unable to inspect (caller falls back to vanilla evaluation).
	 */
	public static int sampleScaledLayers(Compostable compostable, LootContext context, double multiplier) {
		double baseProb = extractBaseProbability(compostable.layers(), context);
		if (baseProb < 0.0) {
			return -1;
		}
		double scaledProb = RngConfigHelper.clampProb(baseProb * multiplier);
		return context.getRandom().nextDouble() < scaledProb ? 1 : 0;
	}

	private static double extractBaseProbability(ResolvableInt layers, LootContext context) {
		if (layers instanceof ResolvableInt.Constant constant) {
			return constant.value() > 0 ? 1.0 : 0.0;
		}
		if (layers instanceof ResolvableInt.Reference ref) {
			Optional<Holder.Reference<ContextIntProvider>> holder =
				context.getResolver().lookupOrThrow(Registries.CONTEXT_INT_PROVIDER).get(ref.key());
			if (holder.isEmpty()) {
				return -1.0;
			}
			return extractFromProvider(holder.get().value(), context);
		}
		return -1.0;
	}

	private static double extractFromProvider(ContextIntProvider provider, LootContext context) {
		if (provider instanceof ConstantValue constant) {
			return constant.value() > 0 ? 1.0 : 0.0;
		}
		if (provider instanceof NumberDispatcher dispatcher) {
			return extractFromProvider(dispatcher.defaultValue().value(), context);
		}
		if (provider instanceof WeightedListValue weightedList) {
			int positiveWeight = 0;
			int totalWeight = 0;
			for (Weighted<Holder<ContextIntProvider>> entry : weightedList.distribution().unwrap()) {
				int w = entry.weight();
				if (w <= 0) {
					continue;
				}
				totalWeight += w;
				ContextIntProvider inner = entry.value().value();
				if (inner instanceof ConstantValue cv && cv.value() > 0) {
					positiveWeight += w;
				} else if (!(inner instanceof ConstantValue) && inner.getInt(context) > 0) {
					positiveWeight += w;
				}
			}
			return totalWeight > 0 ? (double) positiveWeight / (double) totalWeight : -1.0;
		}
		return -1.0;
	}
}
