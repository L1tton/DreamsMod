package com.l1tton.dreamsmod.feature.evidence;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Implements Evidence 2.6.2: Player Death Experience Drop ({@code death_xp}) strictly for target players:
 * - {@code "正常"} (Dream recommended): vanilla {@code min(level * 7, 100)} cap
 * - {@code "关闭"}: cancels experience drop completely (0 XP, bypasses killer enchant XP modifiers)
 * - {@code "原样掉落"}: drops 100% of the player's current effective XP (exact piecewise level sum + progress,
 *   never reading un-decremented cumulative {@code totalExperience}), folding huge XP amounts into at most
 *   16 {@code ExperienceOrb} entities of value {@code 2477} via {@code orb.count} to prevent lag and short NBT overflow.
 */
public final class PlayerDeathXpHandler {
	public static final String MODE_NORMAL = "正常";
	public static final String MODE_DISABLED = "关闭";
	public static final String MODE_EXACT = "原样掉落";

	private static final int MAX_ORB_VALUE = 2477;
	private static final long DIRECT_AWARD_THRESHOLD = (long) MAX_ORB_VALUE * 64L; // 158,528 XP
	private static final int MAX_FOLDED_ORBS = 16;
	private static final long MAX_SAFE_LEVEL_FOR_EXACT_FORMULA = 1_000_000_000L;

	private PlayerDeathXpHandler() {
	}

	/**
	 * Handles {@code LivingEntity.dropExperience} at {@code @At("HEAD")} for a dying {@link ServerPlayer}.
	 *
	 * @return {@code true} if vanilla {@code dropExperience} should be cancelled, {@code false} to fall through to vanilla.
	 */
	public static boolean handlePlayerDeathExperience(ServerPlayer player, ServerLevel level) {
		if (player.wasExperienceConsumed()
			|| player.isSpectator()
			|| level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return false;
		}

		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return false;
		}

		String mode = cfg.getCycle("death_xp");
		if (MODE_DISABLED.equals(mode)) {
			return true;
		}
		if (!MODE_EXACT.equals(mode)) {
			return false;
		}

		long totalXp = calculateCurrentEffectiveXp(player);
		if (totalXp <= 0L) {
			return true;
		}

		spawnExactExperience(level, player.position(), totalXp);
		return true;
	}

	/**
	 * Computes exact current effective experience points from {@code experienceLevel} and {@code experienceProgress}.
	 * Never reads {@code player.totalExperience} (which is not decremented by enchanting/anvils).
	 */
	public static long calculateCurrentEffectiveXp(ServerPlayer player) {
		long level = Math.max(0L, player.experienceLevel);
		long baseXp;
		if (level <= 15L) {
			baseXp = level * level + 6L * level;
		} else if (level <= 30L) {
			baseXp = (5L * level * level - 81L * level + 720L) / 2L;
		} else if (level <= MAX_SAFE_LEVEL_FOR_EXACT_FORMULA) {
			baseXp = (9L * level * level - 325L * level + 4440L) / 2L;
		} else {
			baseXp = Long.MAX_VALUE;
		}

		float progress = Math.clamp(player.experienceProgress, 0.0F, 1.0F);
		long xpForNext = Math.max(0L, player.getXpNeededForNextLevel());
		long partialXp = Math.round((double) progress * (double) xpForNext);

		if (baseXp > Long.MAX_VALUE - partialXp) {
			return Long.MAX_VALUE;
		}
		return baseXp + partialXp;
	}

	private static void spawnExactExperience(ServerLevel level, Vec3 pos, long totalXp) {
		if (totalXp <= DIRECT_AWARD_THRESHOLD) {
			ExperienceOrb.award(level, pos, (int) totalXp);
			return;
		}

		long bulkOrbs = totalXp / MAX_ORB_VALUE;
		int remainder = (int) (totalXp % MAX_ORB_VALUE);

		int orbEntities = (int) Math.min(MAX_FOLDED_ORBS, bulkOrbs);
		long basePerOrb = bulkOrbs / orbEntities;
		long extraOneCount = bulkOrbs % orbEntities;

		for (int i = 0; i < orbEntities; i++) {
			long countForOrb = basePerOrb + (i < extraOneCount ? 1L : 0L);
			int clampedCount = (int) Math.min(countForOrb, Integer.MAX_VALUE);
			if (clampedCount <= 0) {
				continue;
			}
			ExperienceOrb orb = new ExperienceOrb(level, pos, Vec3.ZERO, MAX_ORB_VALUE);
			orb.count = clampedCount;
			level.addFreshEntity(orb);
		}

		if (remainder > 0) {
			ExperienceOrb.award(level, pos, remainder);
		}
	}
}
