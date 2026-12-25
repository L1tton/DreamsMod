package com.l1tton.dreamsmod.feature.rng;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Re-entrancy-safe {@link ThreadLocal} context carriers for MC 26.4 execution layers
 * where the triggering {@code ServerPlayer} is only available one call frame above.
 */
public final class RngContextThreads {
	public enum RandomChanceMode {
		/** Replace the vanilla probability directly with {@code value} in [0, 1]. */
		OVERRIDE,
		/** Multiply the vanilla probability by {@code value} and clamp to [0, 1]. */
		MULTIPLY
	}

	public record RandomChanceContext(RandomChanceMode mode, float value) {
	}

	private static final ThreadLocal<UUID> DURABILITY_PLAYER = new ThreadLocal<>();
	private static final ThreadLocal<RandomChanceContext> ENCHANT_RANDOM_CHANCE = new ThreadLocal<>();
	private static final ThreadLocal<UUID> ENCHANTING_PLAYER = new ThreadLocal<>();
	private static final ThreadLocal<UUID> GRINDSTONE_PLAYER = new ThreadLocal<>();
	private static final ThreadLocal<UUID> BONEMEAL_PLAYER = new ThreadLocal<>();
	private static final ThreadLocal<UUID> FURNACE_PLAYER = new ThreadLocal<>();

	private RngContextThreads() {
	}

	// ---- Unbreaking (ItemStack.processDurabilityChange -> RemoveBinomial.process) ----
	public static @Nullable UUID pushDurabilityPlayer(@Nullable UUID playerUuid) {
		UUID prev = DURABILITY_PLAYER.get();
		if (playerUuid == null) {
			DURABILITY_PLAYER.remove();
		} else {
			DURABILITY_PLAYER.set(playerUuid);
		}
		return prev;
	}

	public static void popDurabilityPlayer(@Nullable UUID prev) {
		if (prev == null) {
			DURABILITY_PLAYER.remove();
		} else {
			DURABILITY_PLAYER.set(prev);
		}
	}

	public static @Nullable UUID currentDurabilityPlayer() {
		return DURABILITY_PLAYER.get();
	}

	// ---- Soul Speed & Thorns (Enchantment -> LootItemRandomChanceCondition.test) ----
	public static @Nullable RandomChanceContext pushEnchantRandomChance(@Nullable RandomChanceContext ctx) {
		RandomChanceContext prev = ENCHANT_RANDOM_CHANCE.get();
		if (ctx == null) {
			ENCHANT_RANDOM_CHANCE.remove();
		} else {
			ENCHANT_RANDOM_CHANCE.set(ctx);
		}
		return prev;
	}

	public static void popEnchantRandomChance(@Nullable RandomChanceContext prev) {
		if (prev == null) {
			ENCHANT_RANDOM_CHANCE.remove();
		} else {
			ENCHANT_RANDOM_CHANCE.set(prev);
		}
	}

	public static @Nullable RandomChanceContext currentEnchantRandomChance() {
		return ENCHANT_RANDOM_CHANCE.get();
	}

	// ---- Enchanting Table (EnchantmentMenu.getEnchantmentList -> EnchantmentHelper.selectEnchantment) ----
	public static @Nullable UUID pushEnchantingPlayer(@Nullable UUID playerUuid) {
		UUID prev = ENCHANTING_PLAYER.get();
		if (playerUuid == null) {
			ENCHANTING_PLAYER.remove();
		} else {
			ENCHANTING_PLAYER.set(playerUuid);
		}
		return prev;
	}

	public static void popEnchantingPlayer(@Nullable UUID prev) {
		if (prev == null) {
			ENCHANTING_PLAYER.remove();
		} else {
			ENCHANTING_PLAYER.set(prev);
		}
	}

	public static @Nullable UUID currentEnchantingPlayer() {
		return ENCHANTING_PLAYER.get();
	}

	// ---- Grindstone XP (GrindstoneMenu$4.onTake -> getExperienceAmount) ----
	public static @Nullable UUID pushGrindstonePlayer(@Nullable UUID playerUuid) {
		UUID prev = GRINDSTONE_PLAYER.get();
		if (playerUuid == null) {
			GRINDSTONE_PLAYER.remove();
		} else {
			GRINDSTONE_PLAYER.set(playerUuid);
		}
		return prev;
	}

	public static void popGrindstonePlayer(@Nullable UUID prev) {
		if (prev == null) {
			GRINDSTONE_PLAYER.remove();
		} else {
			GRINDSTONE_PLAYER.set(prev);
		}
	}

	public static @Nullable UUID currentGrindstonePlayer() {
		return GRINDSTONE_PLAYER.get();
	}

	// ---- Bone Meal (BoneMealItem.useOn -> Sapling/Azalea/Mushroom/NetherFungus/Beetroot) ----
	public static @Nullable UUID pushBonemealPlayer(@Nullable UUID playerUuid) {
		UUID prev = BONEMEAL_PLAYER.get();
		if (playerUuid == null) {
			BONEMEAL_PLAYER.remove();
		} else {
			BONEMEAL_PLAYER.set(playerUuid);
		}
		return prev;
	}

	public static void popBonemealPlayer(@Nullable UUID prev) {
		if (prev == null) {
			BONEMEAL_PLAYER.remove();
		} else {
			BONEMEAL_PLAYER.set(prev);
		}
	}

	public static @Nullable UUID currentBonemealPlayer() {
		return BONEMEAL_PLAYER.get();
	}

	// ---- Furnace Smelting XP (awardUsedRecipesAndPopExperience -> createExperience) ----
	public static @Nullable UUID pushFurnacePlayer(@Nullable UUID playerUuid) {
		UUID prev = FURNACE_PLAYER.get();
		if (playerUuid == null) {
			FURNACE_PLAYER.remove();
		} else {
			FURNACE_PLAYER.set(playerUuid);
		}
		return prev;
	}

	public static void popFurnacePlayer(@Nullable UUID prev) {
		if (prev == null) {
			FURNACE_PLAYER.remove();
		} else {
			FURNACE_PLAYER.set(prev);
		}
	}

	public static @Nullable UUID currentFurnacePlayer() {
		return FURNACE_PLAYER.get();
	}
}
