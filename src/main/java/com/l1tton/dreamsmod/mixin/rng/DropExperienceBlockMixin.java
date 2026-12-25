package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [31] Ore & sculk mining XP multiplier (covers all {@link DropExperienceBlock} & {@code RedStoneOreBlock}).
 * Uses MC 26.4 {@code breaker} parameter; preserves Silk Touch zero-XP behavior via {@code processBlockExperience}.
 */
@Mixin(DropExperienceBlock.class)
public abstract class DropExperienceBlockMixin extends Block {
	protected DropExperienceBlockMixin(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@WrapOperation(
		method = "spawnAfterBreak",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/DropExperienceBlock;tryDropExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/util/valueproviders/IntProvider;)V"
		)
	)
	private void dreamsmod$scaleOreMiningXp(
		DropExperienceBlock instance,
		ServerLevel level,
		BlockPos pos,
		ItemStack tool,
		IntProvider xpRange,
		Operation<Void> original,
		BlockState state,
		ServerLevel levelArg,
		BlockPos posArg,
		ItemStack toolArg,
		boolean dropExperience,
		@Nullable Entity breaker
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(breaker);
		if (cfg == null) {
			original.call(instance, level, pos, tool, xpRange);
			return;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_MINING_XP_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			original.call(instance, level, pos, tool, xpRange);
			return;
		}
		int experience = EnchantmentHelper.processBlockExperience(level, tool, xpRange.sample(level.getRandom()));
		if (experience > 0) {
			this.popExperience(level, pos, RngConfigHelper.scalePositiveInt(experience, mult));
		}
	}
}
