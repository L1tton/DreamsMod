package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [20]/[31] Spawner breaking XP multiplier (vanilla 15-43 XP, uses MC 26.4 {@code breaker} parameter).
 */
@Mixin(SpawnerBlock.class)
public abstract class SpawnerBlockMixin {
	@WrapOperation(
		method = "spawnAfterBreak",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/SpawnerBlock;popExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;I)V"
		)
	)
	private void dreamsmod$scaleSpawnerXp(
		SpawnerBlock instance,
		ServerLevel level,
		BlockPos pos,
		int amount,
		Operation<Void> original,
		BlockState state,
		ServerLevel levelArg,
		BlockPos posArg,
		ItemStack tool,
		boolean dropExperience,
		@Nullable Entity breaker
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(breaker);
		if (cfg != null && amount > 0) {
			double mult = cfg.getDouble(RngConfigHelper.OPT_MINING_XP_MULT);
			if (!RngConfigHelper.isDefaultMultiplier(mult)) {
				amount = RngConfigHelper.scalePositiveInt(amount, mult);
			}
		}
		original.call(instance, level, pos, amount);
	}
}
