package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [27] Harmful food status-effect chance multiplier (rotten flesh, raw chicken, poisonous potato,
 * pufferfish, spider eye). Explicitly filters for {@link MobEffectCategory#HARMFUL} effects only
 * so Golden Apples and Enchanted Golden Apples are never affected.
 */
@Mixin(ApplyStatusEffectsConsumeEffect.class)
public abstract class ApplyStatusEffectsConsumeEffectMixin {
	@Shadow
	@Final
	private List<MobEffectInstance> effects;

	@ModifyExpressionValue(
		method = "apply",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/world/item/consume_effects/ApplyStatusEffectsConsumeEffect;probability:F"
		)
	)
	private float dreamsmod$scaleHarmfulFoodProbability(
		float original, Level level, ItemStack stack, LivingEntity user
	) {
		if (!this.dreamsmod$isAllHarmful()) {
			return original;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(user);
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_FOOD_HARMFUL_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (original * mult));
	}

	@Unique
	private boolean dreamsmod$isAllHarmful() {
		if (this.effects.isEmpty()) {
			return false;
		}
		for (MobEffectInstance effect : this.effects) {
			if (effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) {
				return false;
			}
		}
		return true;
	}
}
