package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.EndermanSpawnScaler;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [26] Scales Overworld & Nether Enderman natural spawn weight in {@code NaturalSpawner.mobsAt}
 * (vanilla 1.0× -> Dream preset 4.0×), strictly gated by 128-block nearest non-spectator target player.
 */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
	@ModifyReturnValue(method = "mobsAt", at = @At("RETURN"))
	private static WeightedList<MobSpawnSettings.SpawnerData> dreamsmod$scaleEndermanWeight(
		WeightedList<MobSpawnSettings.SpawnerData> original,
		ServerLevel level,
		StructureManager structureManager,
		ChunkGenerator generator,
		MobCategory mobCategory,
		BlockPos pos
	) {
		return EndermanSpawnScaler.scaleMobsAt(level, mobCategory, pos, original);
	}
}
