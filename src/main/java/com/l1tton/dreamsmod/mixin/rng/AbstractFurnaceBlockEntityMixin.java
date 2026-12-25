package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [31] Furnace smelting XP output multiplier for target players collecting smelted results.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
	@WrapOperation(
		method = "awardUsedRecipesAndPopExperience",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;getRecipesToAwardAndPopExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;)Ljava/util/List;"
		)
	)
	private List<RecipeHolder<?>> dreamsmod$wrapFurnacePlayer(
		AbstractFurnaceBlockEntity instance,
		ServerLevel level,
		Vec3 position,
		Operation<List<RecipeHolder<?>>> original,
		ServerPlayer player
	) {
		UUID prev = RngContextThreads.pushFurnacePlayer(player != null ? player.getUUID() : null);
		try {
			return original.call(instance, level, position);
		} finally {
			RngContextThreads.popFurnacePlayer(prev);
		}
	}

	@WrapOperation(
		method = "createExperience",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"
		)
	)
	private static void dreamsmod$scaleFurnaceXp(
		ServerLevel level, Vec3 pos, int xpReward, Operation<Void> original
	) {
		if (xpReward > 0) {
			PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentFurnacePlayer());
			if (cfg != null) {
				double mult = cfg.getDouble(RngConfigHelper.OPT_MINING_XP_MULT);
				if (!RngConfigHelper.isDefaultMultiplier(mult)) {
					xpReward = RngConfigHelper.scalePositiveInt(xpReward, mult);
				}
			}
		}
		original.call(level, pos, xpReward);
	}
}
