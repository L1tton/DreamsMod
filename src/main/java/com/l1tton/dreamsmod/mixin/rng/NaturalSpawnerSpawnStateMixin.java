package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.EndermanSpawnScaler;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * [26] Scales Enderman {@code mobSpawnCost.energyBudget()} in Warped Forest / Soul Sand Valley
 * synchronously with {@link NaturalSpawnerMixin} (Dream preset: 4.0×), and blocks Enderman spawns at 0.0×.
 */
@Mixin(NaturalSpawner.SpawnState.class)
public abstract class NaturalSpawnerSpawnStateMixin {
	@Inject(method = "canSpawn", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$checkZeroEndermanSpawn(
		EntityType<?> type, Level level, BlockPos testPos, ChunkAccess chunk, CallbackInfoReturnable<Boolean> cir
	) {
		double mult = EndermanSpawnScaler.getEndermanMultiplierForSpawnState(type, level, testPos);
		if (mult <= 0.0) {
			cir.setReturnValue(false);
		}
	}

	@ModifyExpressionValue(
		method = "canSpawn",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/MobSpawnSettings$MobSpawnCost;energyBudget()D"
		)
	)
	private double dreamsmod$scaleEndermanEnergyBudget(
		double original, EntityType<?> type, Level level, BlockPos testPos, ChunkAccess chunk
	) {
		double mult = EndermanSpawnScaler.getEndermanMultiplierForSpawnState(type, level, testPos);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return original * mult;
	}
}
