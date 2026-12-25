package com.l1tton.dreamsmod.feature.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;

/**
 * [26] Enderman natural spawn weight & spawn-cost energy budget scaler (Dream preset: 4.0×).
 *
 * Strictly gated by:
 * 1) Non-End dimensions (Overworld / Nether; leaves The End untouched).
 * 2) Nearest non-spectator player within 128 blocks belonging to {@code targetPlayers}.
 * 3) Synchronized double-keyed cache ({@code IdentityHashMap} by vanilla {@link WeightedList}
 *    and quantized multiplier key) to avoid per-attempt allocations while supporting multiple
 *    target players with different multipliers.
 */
public final class EndermanSpawnScaler {
	private static final IdentityHashMap<WeightedList<MobSpawnSettings.SpawnerData>, Int2ObjectOpenHashMap<WeightedList<MobSpawnSettings.SpawnerData>>> CACHE =
		new IdentityHashMap<>();

	private EndermanSpawnScaler() {
	}

	public static synchronized void clearCache() {
		CACHE.clear();
	}

	public static WeightedList<MobSpawnSettings.SpawnerData> scaleMobsAt(
		ServerLevel level,
		MobCategory mobCategory,
		BlockPos pos,
		WeightedList<MobSpawnSettings.SpawnerData> vanilla
	) {
		if (mobCategory != MobCategory.MONSTER || vanilla.isEmpty() || level.dimension() == Level.END) {
			return vanilla;
		}

		// Quick scan: if this biome/structure list does not contain Enderman at all, skip lookup.
		boolean hasEnderman = false;
		List<Weighted<MobSpawnSettings.SpawnerData>> entries = vanilla.unwrap();
		for (int i = 0, n = entries.size(); i < n; i++) {
			if (entries.get(i).value().type() == EntityTypes.ENDERMAN) {
				hasEnderman = true;
				break;
			}
		}
		if (!hasEnderman) {
			return vanilla;
		}

		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, pos);
		if (cfg == null) {
			return vanilla;
		}

		double mult = cfg.getDouble(RngConfigHelper.OPT_ENDERMAN_SPAWN);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return vanilla;
		}

		int multKey = Math.max(0, (int) Math.round(mult * 100.0));
		return getOrBuildScaledList(vanilla, entries, multKey, mult);
	}

	private static synchronized WeightedList<MobSpawnSettings.SpawnerData> getOrBuildScaledList(
		WeightedList<MobSpawnSettings.SpawnerData> vanilla,
		List<Weighted<MobSpawnSettings.SpawnerData>> entries,
		int multKey,
		double mult
	) {
		Int2ObjectOpenHashMap<WeightedList<MobSpawnSettings.SpawnerData>> byMult =
			CACHE.computeIfAbsent(vanilla, ignored -> new Int2ObjectOpenHashMap<>(4));
		WeightedList<MobSpawnSettings.SpawnerData> cached = byMult.get(multKey);
		if (cached != null) {
			return cached;
		}

		List<Weighted<MobSpawnSettings.SpawnerData>> rebuilt = new ArrayList<>(entries.size());
		for (int i = 0, n = entries.size(); i < n; i++) {
			Weighted<MobSpawnSettings.SpawnerData> entry = entries.get(i);
			if (entry.value().type() == EntityTypes.ENDERMAN) {
				if (multKey == 0) {
					// 0.0× disables Enderman spawning in non-End dimensions for this target player
					continue;
				}
				int newWeight = Math.max(1, (int) Math.round(entry.weight() * mult));
				rebuilt.add(new Weighted<>(entry.value(), newWeight));
			} else {
				rebuilt.add(entry);
			}
		}

		WeightedList<MobSpawnSettings.SpawnerData> scaled = rebuilt.isEmpty() ? WeightedList.of() : WeightedList.of(rebuilt);
		byMult.put(multKey, scaled);
		return scaled;
	}

	/**
	 * Resolves the active Enderman spawn multiplier for {@code SpawnState.canSpawn}.
	 * Returns {@code 1.0} if untouched (non-Enderman, End dimension, or nearest player not target).
	 */
	public static double getEndermanMultiplierForSpawnState(EntityType<?> type, Level level, BlockPos testPos) {
		if (type != EntityTypes.ENDERMAN || !(level instanceof ServerLevel serverLevel) || serverLevel.dimension() == Level.END) {
			return 1.0;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(serverLevel, testPos);
		if (cfg == null) {
			return 1.0;
		}
		return cfg.getDouble(RngConfigHelper.OPT_ENDERMAN_SPAWN);
	}
}
