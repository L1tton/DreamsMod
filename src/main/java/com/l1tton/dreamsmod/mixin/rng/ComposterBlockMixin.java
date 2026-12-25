package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.ComposterRngHelper;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [29] MC 26.4 Composter add-layer chance multiplier ({@code ComposterBlock.addLayer} execution layer).
 * Preserves vanilla 100% first-layer guarantee on empty composters ({@code LEVEL == 0}) and leaves hopper fills vanilla.
 */
@Mixin(ComposterBlock.class)
public abstract class ComposterBlockMixin {
	@WrapOperation(
		method = "addLayer",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/storage/loot/providers/number/ints/ResolvableInt;get(Lnet/minecraft/world/level/storage/loot/LootContext;I)I"
		)
	)
	private static int dreamsmod$scaleComposterLayerChance(
		ResolvableInt layers,
		LootContext context,
		int defaultValue,
		Operation<Integer> original,
		@Nullable Entity sourceEntity,
		BlockState state,
		ServerLevel level,
		BlockPos pos,
		Compostable compostable
	) {
		int fillLevel = state.getValue(ComposterBlock.LEVEL);
		if (fillLevel > 0) {
			PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(sourceEntity);
			if (cfg != null) {
				double mult = cfg.getDouble(RngConfigHelper.OPT_COMPOSTER_CHANCE_MULT);
				if (!RngConfigHelper.isDefaultMultiplier(mult)) {
					int scaled = ComposterRngHelper.sampleScaledLayers(compostable, context, mult);
					if (scaled >= 0) {
						return scaled;
					}
				}
			}
		}
		return original.call(layers, context, defaultValue);
	}
}
