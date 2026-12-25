package com.l1tton.dreamsmod.feature.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Central option keys and strict {@code targetPlayers} isolation lookup utilities for {@code rng}.
 */
public final class RngConfigHelper {
	public static final double PROXIMITY_RADIUS = 128.0;
	public static final double WORLDGEN_PROXIMITY_RADIUS = 512.0;

	// Group 1: Dream parameters (ONLY these 2 change in Dream preset)
	public static final String OPT_EYE_BREAK = "eye_break";
	public static final String OPT_ENDERMAN_SPAWN = "enderman_spawn";

	// Group 2: Projectiles, fireworks & fishing
	public static final String OPT_PEARL_MITE = "pearl_mite";
	public static final String OPT_EGG_CHICK = "egg_chick";
	public static final String OPT_XP_BOTTLE_MULT = "xp_bottle_mult";
	public static final String OPT_FIREWORK_BOOST_MULT = "firework_boost_mult";
	public static final String OPT_ARROW_CRIT_BONUS = "arrow_crit_bonus";
	public static final String OPT_PROJECTILE_SPREAD = "projectile_spread";
	public static final String OPT_FISHING_WAIT_MULT = "fishing_wait_mult";

	// Group 3: Gear durability, anvil & enchanting
	public static final String OPT_ANVIL_DMG = "anvil_dmg";
	public static final String OPT_UNBREAKING_MULT = "unbreaking_mult";
	public static final String OPT_SOUL_SPEED_DMG = "soul_speed_dmg";
	public static final String OPT_THORNS_MULT = "thorns_mult";
	public static final String OPT_GRINDSTONE_XP_MULT = "grindstone_xp_mult";
	public static final String OPT_ENCHANT_EXTRA_MULT = "enchant_extra_mult";

	// Group 4: Mob taming, breeding & conversion
	public static final String OPT_PET_TAME_MULT = "pet_tame_mult";
	public static final String OPT_HORSE_TAME_MULT = "horse_tame_mult";
	public static final String OPT_CAT_GIFT_CHANCE = "cat_gift_chance";
	public static final String OPT_ZOMBIE_INFECT_CHANCE = "zombie_infect_chance";
	public static final String OPT_ZOMBIE_CURE_SPEED = "zombie_cure_speed";
	public static final String OPT_FOX_EMERALD_CHANCE = "fox_emerald_chance";
	public static final String OPT_RARE_BREED_MULT = "rare_breed_mult";

	// Group 5: Boss, spawner, combat & structures
	public static final String OPT_PORTAL_EYE = "portal_eye";
	public static final String OPT_DRAGON_PERCH_MULT = "dragon_perch_mult";
	public static final String OPT_DRAGON_STRAFE_MULT = "dragon_strafe_mult";
	public static final String OPT_SPAWNER_DELAY_MULT = "spawner_delay_mult";
	public static final String OPT_BLAZE_FLY_SPREAD = "blaze_fly_spread";
	public static final String OPT_ENDERMAN_TP_CHANCE = "enderman_tp_chance";
	public static final String OPT_MOB_EQUIP_DROP_MULT = "mob_equip_drop_mult";

	// Group 6: Food, block catalysis, lava & XP
	public static final String OPT_FOOD_HARMFUL_MULT = "food_harmful_mult";
	public static final String OPT_BONEMEAL_CHANCE_MULT = "bonemeal_chance_mult";
	public static final String OPT_COMPOSTER_CHANCE_MULT = "composter_chance_mult";
	public static final String OPT_FARMLAND_TRAMPLE_MULT = "farmland_trample_mult";
	public static final String OPT_LAVA_IGNITE_MULT = "lava_ignite_mult";
	public static final String OPT_MINING_XP_MULT = "mining_xp_mult";
	public static final String OPT_CROP_GROWTH_MULT = "crop_growth_mult";

	private RngConfigHelper() {
	}

	public static @Nullable PlayerDreamsConfig getConfigIfTarget(@Nullable Entity entity) {
		if (entity instanceof ServerPlayer player) {
			return TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		}
		return null;
	}

	public static @Nullable PlayerDreamsConfig getConfigIfTarget(@Nullable UUID uuid) {
		return TargetPlayerManager.getServerConfigIfTarget(uuid);
	}

	public static @Nullable PlayerDreamsConfig getNearestTargetConfig(@Nullable ServerLevel level, BlockPos pos) {
		if (level == null || pos == null) {
			return null;
		}
		ServerPlayer nearest = TargetPlayerManager.findNearestTarget(level, pos, PROXIMITY_RADIUS);
		return nearest == null ? null : TargetPlayerManager.getServerConfigIfTarget(nearest.getUUID());
	}

	public static @Nullable PlayerDreamsConfig getNearestTargetConfig(@Nullable ServerLevel level, Vec3 pos) {
		if (level == null || pos == null) {
			return null;
		}
		ServerPlayer nearest = TargetPlayerManager.findNearestTarget(level, pos, PROXIMITY_RADIUS);
		return nearest == null ? null : TargetPlayerManager.getServerConfigIfTarget(nearest.getUUID());
	}

	public static @Nullable PlayerDreamsConfig getNearestTargetConfig(@Nullable ServerLevel level, double x, double y, double z) {
		if (level == null) {
			return null;
		}
		ServerPlayer nearest = TargetPlayerManager.findNearestTarget(level, x, y, z, PROXIMITY_RADIUS);
		return nearest == null ? null : TargetPlayerManager.getServerConfigIfTarget(nearest.getUUID());
	}

	public static @Nullable PlayerDreamsConfig getNearestTargetConfigAsync(
		@Nullable ResourceKey<Level> dimension, double x, double y, double z, double maxDist
	) {
		return TargetPlayerManager.findNearestTargetConfigAsync(dimension, x, y, z, maxDist);
	}

	public static @Nullable PlayerDreamsConfig getBreedingTargetConfig(@Nullable Animal parent1, @Nullable Entity parent2) {
		if (parent1 != null) {
			PlayerDreamsConfig cfg = getConfigIfTarget(parent1.getLoveCause());
			if (cfg != null) {
				return cfg;
			}
		}
		if (parent2 instanceof Animal animal2) {
			return getConfigIfTarget(animal2.getLoveCause());
		}
		return null;
	}

	public static boolean isDefaultMultiplier(double multiplier) {
		return Math.abs(multiplier - 1.0) < 1.0E-6;
	}

	public static boolean isDefaultPercent(double percent, double vanillaPercent) {
		return Math.abs(percent - vanillaPercent) < 1.0E-6;
	}

	public static double clampProb(double p) {
		return Math.clamp(p, 0.0, 1.0);
	}

	public static float clampProb(float p) {
		return Math.clamp(p, 0.0F, 1.0F);
	}

	public static int scalePositiveInt(int value, double multiplier) {
		return Math.max(1, (int) Math.round(value * multiplier));
	}

	public static int scaleNonNegativeInt(int value, double multiplier) {
		return Math.max(0, (int) Math.round(value * multiplier));
	}
}
