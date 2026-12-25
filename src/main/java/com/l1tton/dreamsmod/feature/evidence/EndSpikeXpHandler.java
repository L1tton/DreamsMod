package com.l1tton.dreamsmod.feature.evidence;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;

/**
 * Implements Evidence 2.6.1: Approaching an End obsidian pillar with >100 effective XP
 * silently resets the target player's experience to exactly 100 XP (Level 7 + 9/21 bar),
 * matching vanilla death XP drop cap. Re-arms only after leaving {@code triggerDist + 4.0} blocks.
 */
public final class EndSpikeXpHandler {
	private static final float LEVEL_7_EXACT_100_XP_PROGRESS = 9.0F / 21.0F;
	private static final float PROGRESS_EPSILON = 1.0E-5F;
	private static final double REARM_HYSTERESIS_BLOCKS = 4.0;

	private EndSpikeXpHandler() {
	}

	public static void tick(ServerPlayer player) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return;
		}
		if (!player.isAlive() || player.isSpectator() || player.level().dimension() != Level.END) {
			duck.dreamsmod$setInEndSpikeZone(false);
			return;
		}

		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null || !cfg.getBool("end_xp")) {
			duck.dreamsmod$setInEndSpikeZone(false);
			return;
		}

		double triggerDist = cfg.getDouble("end_xp_dist");
		double rearmDist = triggerDist + REARM_HYSTERESIS_BLOCKS;

		List<EndSpikeFeature.EndSpike> spikes = EndSpikeFeature.getSpikesForLevel(player.level());
		double minWallDist = Double.POSITIVE_INFINITY;
		double px = player.getX();
		double pz = player.getZ();

		for (EndSpikeFeature.EndSpike spike : spikes) {
			double wallDist = Math.hypot(px - (spike.getCenterX() + 0.5), pz - (spike.getCenterZ() + 0.5))
				- (spike.getRadius() + 0.5);
			if (wallDist < minWallDist) {
				minWallDist = wallDist;
			}
		}

		if (duck.dreamsmod$isInEndSpikeZone()) {
			if (minWallDist > rearmDist) {
				duck.dreamsmod$setInEndSpikeZone(false);
			}
			return;
		}

		if (minWallDist <= triggerDist) {
			// Check CURRENT effective XP > 100 (NEVER check historical cumulative totalExperience!)
			boolean over100EffectiveXp = player.experienceLevel > 7
				|| (player.experienceLevel == 7 && player.experienceProgress > LEVEL_7_EXACT_100_XP_PROGRESS + PROGRESS_EPSILON);
			if (over100EffectiveXp) {
				player.totalExperience = 100;
				player.experienceLevel = 0;
				player.setExperienceLevels(7);
				player.setExperiencePoints(9);
				duck.dreamsmod$setInEndSpikeZone(true);
			}
		}
	}
}
