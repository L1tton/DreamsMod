package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.TargetedConditionalEffect;
import net.minecraft.world.item.enchantment.effects.AllOf;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.item.enchantment.effects.DamageEntity;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [10] Soul Speed boot durability wear chance (vanilla 4%, {@code soul_speed.json} execution layer)
 * & [11] Thorns trigger chance multiplier (vanilla 15% * level, {@code thorns.json} execution layer).
 */
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
	@WrapOperation(
		method = "runLocationChangedEffects",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/ConditionalEffect;matches(Lnet/minecraft/world/level/storage/loot/LootContext;)Z"
		)
	)
	private boolean dreamsmod$wrapSoulSpeedDurabilityChance(
		ConditionalEffect<?> filteredEffect,
		LootContext context,
		Operation<Boolean> original,
		ServerLevel serverLevel,
		int enchantmentLevel,
		EnchantedItemInUse item,
		LivingEntity entity
	) {
		if (item.inSlot() == EquipmentSlot.FEET && filteredEffect.effect() instanceof ChangeItemDamage) {
			PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(entity);
			if (cfg != null) {
				double chancePercent = cfg.getDouble(RngConfigHelper.OPT_SOUL_SPEED_DMG);
				if (!RngConfigHelper.isDefaultPercent(chancePercent, 4.0)) {
					RngContextThreads.RandomChanceContext prev = RngContextThreads.pushEnchantRandomChance(
						new RngContextThreads.RandomChanceContext(
							RngContextThreads.RandomChanceMode.OVERRIDE,
							RngConfigHelper.clampProb((float) (chancePercent / 100.0))
						)
					);
					try {
						return original.call(filteredEffect, context);
					} finally {
						RngContextThreads.popEnchantRandomChance(prev);
					}
				}
			}
		}
		return original.call(filteredEffect, context);
	}

	@WrapOperation(
		method = "doPostAttack(Lnet/minecraft/world/item/enchantment/TargetedConditionalEffect;Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/TargetedConditionalEffect;matches(Lnet/minecraft/world/level/storage/loot/LootContext;)Z"
		)
	)
	private static boolean dreamsmod$wrapThornsTriggerChance(
		TargetedConditionalEffect<EnchantmentEntityEffect> effect,
		LootContext context,
		Operation<Boolean> original,
		TargetedConditionalEffect<EnchantmentEntityEffect> effectArg,
		ServerLevel serverLevel,
		int enchantmentLevel,
		EnchantedItemInUse item,
		Entity victim,
		DamageSource damageSource
	) {
		if (effect.enchanted() == EnchantmentTarget.VICTIM
			&& effect.affected() == EnchantmentTarget.ATTACKER
			&& dreamsmod$containsThornsDamage(effect.effect())) {
			PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(victim);
			if (cfg != null) {
				double mult = cfg.getDouble(RngConfigHelper.OPT_THORNS_MULT);
				if (!RngConfigHelper.isDefaultMultiplier(mult)) {
					RngContextThreads.RandomChanceContext prev = RngContextThreads.pushEnchantRandomChance(
						new RngContextThreads.RandomChanceContext(RngContextThreads.RandomChanceMode.MULTIPLY, (float) mult)
					);
					try {
						return original.call(effect, context);
					} finally {
						RngContextThreads.popEnchantRandomChance(prev);
					}
				}
			}
		}
		return original.call(effect, context);
	}

	@Unique
	private static boolean dreamsmod$containsThornsDamage(EnchantmentEntityEffect effect) {
		if (effect instanceof DamageEntity damageEntity) {
			return damageEntity.damageType().is(DamageTypes.THORNS);
		}
		if (effect instanceof AllOf.EntityEffects allOf) {
			for (EnchantmentEntityEffect sub : allOf.effects()) {
				if (dreamsmod$containsThornsDamage(sub)) {
					return true;
				}
			}
		}
		return false;
	}
}
