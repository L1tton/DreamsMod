package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.state.TargetPlayerManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Evidence 2.6.2: Allows underground slimes (Y < 40) to spawn in any chunk when the nearest
 * non-spectator player within 128 blocks is a target player with {@code slime_chunk} enabled.
 * Strictly intercepts {@code ordinal = 1} ({@code WorldgenRandom.seedSlimeChunk(...).nextInt(10)})
 * while preserving {@code ordinal = 0} (swamp brightness) and {@code ordinal = 2} (10% underground dilution).
 */
@Mixin(Slime.class)
public abstract class SlimeSpawnMixin {
	@WrapOperation(
		method = "checkSlimeSpawnRules",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal = 1)
	)
	private static int dreamsmod$bypassSlimeChunkCheck(
		RandomSource instance,
		int bound,
		Operation<Integer> original,
		EntityType<Slime> type,
		LevelAccessor level,
		EntitySpawnReason spawnReason,
		BlockPos pos,
		RandomSource random
	) {
		if (level instanceof ServerLevel serverLevel
			&& TargetPlayerManager.isTargetNearWith(serverLevel, pos, 128.0, cfg -> cfg.getBool("slime_chunk"))) {
			return 0;
		}
		return original.call(instance, bound);
	}
}
