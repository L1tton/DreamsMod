package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [10]/[11] Consumes active {@link RngContextThreads#currentEnchantRandomChance()}
 * during Soul Speed / Thorns predicate evaluation without touching loot tables or other enchantments.
 */
@Mixin(LootItemRandomChanceCondition.class)
public abstract class LootItemRandomChanceConditionMixin {
	@ModifyExpressionValue(
		method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/storage/loot/providers/number/floats/ContextFloatProvider;getFloat(Lnet/minecraft/world/level/storage/loot/LootContext;)F"
		)
	)
	private float dreamsmod$applyEnchantRandomChance(float original) {
		RngContextThreads.RandomChanceContext ctx = RngContextThreads.currentEnchantRandomChance();
		if (ctx == null) {
			return original;
		}
		return switch (ctx.mode()) {
			case OVERRIDE -> RngConfigHelper.clampProb(ctx.value());
			case MULTIPLY -> RngConfigHelper.clampProb(original * ctx.value());
		};
	}
}
