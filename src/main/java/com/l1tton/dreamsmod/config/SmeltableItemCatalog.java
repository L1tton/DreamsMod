package com.l1tton.dreamsmod.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.jspecify.annotations.Nullable;

/**
 * Common-safe catalog of all item IDs producible by furnace / blast furnace / smoker recipes.
 * Server collects dynamically from {@code RecipeManager} (including datapack cooking recipes)
 * and syncs them via {@code SyncLootCatalogPayload}; {@link #VANILLA_FALLBACK} provides the
 * complete MC 26.4 vanilla set when reading before sync or in read-only preview.
 */
public final class SmeltableItemCatalog {
	public static final int MAX_SMELTABLE_ITEMS = 4096;

	/**
	 * Complete deterministic set of all 61 MC 26.4 vanilla furnace / blast furnace / smoker outputs
	 * extracted directly from {@code data/minecraft/recipe/} ({@code smelting}/{@code blasting}/{@code smoking}).
	 */
	public static final Set<Identifier> VANILLA_FALLBACK;

	static {
		String[] paths = {
			"baked_potato",
			"black_glazed_terracotta",
			"blue_glazed_terracotta",
			"brick",
			"brown_glazed_terracotta",
			"charcoal",
			"coal",
			"cooked_beef",
			"cooked_chicken",
			"cooked_cod",
			"cooked_mutton",
			"cooked_porkchop",
			"cooked_rabbit",
			"cooked_salmon",
			"copper_ingot",
			"copper_nugget",
			"cracked_deepslate_bricks",
			"cracked_deepslate_tiles",
			"cracked_nether_bricks",
			"cracked_polished_blackstone_bricks",
			"cracked_stone_bricks",
			"cyan_glazed_terracotta",
			"deepslate",
			"diamond",
			"dried_kelp",
			"emerald",
			"glass",
			"gold_ingot",
			"gold_nugget",
			"gray_glazed_terracotta",
			"green_dye",
			"green_glazed_terracotta",
			"iron_ingot",
			"iron_nugget",
			"lapis_lazuli",
			"leaf_litter",
			"light_blue_glazed_terracotta",
			"light_gray_glazed_terracotta",
			"lime_dye",
			"lime_glazed_terracotta",
			"magenta_glazed_terracotta",
			"nether_brick",
			"netherite_scrap",
			"orange_glazed_terracotta",
			"pink_glazed_terracotta",
			"popped_chorus_fruit",
			"purple_glazed_terracotta",
			"quartz",
			"red_glazed_terracotta",
			"redstone",
			"resin_brick",
			"smooth_basalt",
			"smooth_quartz",
			"smooth_red_sandstone",
			"smooth_sandstone",
			"smooth_stone",
			"sponge",
			"stone",
			"terracotta",
			"white_glazed_terracotta",
			"yellow_glazed_terracotta"
		};
		LinkedHashSet<Identifier> set = new LinkedHashSet<>(paths.length);
		for (String p : paths) {
			set.add(Identifier.withDefaultNamespace(p));
		}
		VANILLA_FALLBACK = Collections.unmodifiableSet(set);
	}

	private SmeltableItemCatalog() {
	}

	/**
	 * Scans the server's active {@code RecipeManager} for all {@code SMELTING}, {@code BLASTING},
	 * and {@code SMOKING} recipes (excluding campfire) and extracts their unique output item IDs.
	 */
	public static List<Identifier> collectFromServer(@Nullable MinecraftServer server) {
		if (server == null) {
			return List.copyOf(VANILLA_FALLBACK);
		}
		LinkedHashSet<Identifier> found = new LinkedHashSet<>();
		SingleRecipeInput emptyInput = new SingleRecipeInput(ItemStack.EMPTY);
		for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
			if (!(holder.value() instanceof AbstractCookingRecipe cooking)) {
				continue;
			}
			RecipeType<?> type = cooking.getType();
			if (type != RecipeType.SMELTING && type != RecipeType.BLASTING && type != RecipeType.SMOKING) {
				continue;
			}
			ItemStack result = cooking.assemble(emptyInput);
			if (result.isEmpty()) {
				continue;
			}
			Item item = result.getItem();
			if (item == Items.AIR) {
				continue;
			}
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (id != null) {
				found.add(id);
				if (found.size() >= MAX_SMELTABLE_ITEMS) {
					break;
				}
			}
		}
		if (found.isEmpty()) {
			return List.copyOf(VANILLA_FALLBACK);
		}
		List<Identifier> sorted = new ArrayList<>(found);
		Collections.sort(sorted);
		return List.copyOf(sorted);
	}
}
