package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [23] Mob natural equipment drop chance multiplier (vanilla 8.5% base + Looting).
 * Leaves preserved/picked-up player equipment ({@code dropChance > 1.0F}) strictly untouched.
 */
@Mixin(Mob.class)
public abstract class MobEquipDropMixin {
	@ModifyExpressionValue(
		method = "dropCustomDeathLoot",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processEquipmentDropChance(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F"
		)
	)
	private float dreamsmod$scaleMobEquipDropChance(
		float original, ServerLevel level, DamageSource source, boolean killedByPlayer
	) {
		if (original > 1.0F || original <= 0.0F) {
			return original;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(source.getEntity());
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_MOB_EQUIP_DROP_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (original * mult));
	}
}
