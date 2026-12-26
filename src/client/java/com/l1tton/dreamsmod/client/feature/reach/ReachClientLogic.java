package com.l1tton.dreamsmod.client.feature.reach;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.feature.reach.ReachLogic;

/**
 * Client-only reach & nameplate rendering helpers.
 * Strictly active only when the local player is authorized in {@link ClientConfigBridge}.
 */
public final class ReachClientLogic {
	public static final double VANILLA_NAME_TAG_DISTANCE = 64.0;
	public static final double VANILLA_BELOW_NAME_DISTANCE = 10.0;
	public static final double VANILLA_SNEAK_NAME_TAG_DISTANCE = 32.0;

	private ReachClientLogic() {
	}

	public static double getEffectiveNameTagDistance(double vanillaDistance) {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return vanillaDistance;
		}
		double configured = ClientConfigBridge.getConfig().getDouble("name_tag_distance");
		if (Math.abs(configured - VANILLA_NAME_TAG_DISTANCE) <= ReachLogic.EPS) {
			return vanillaDistance;
		}
		return configured;
	}

	public static double getEffectiveBelowNameDistance(double vanillaDistance) {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return vanillaDistance;
		}
		double configured = ClientConfigBridge.getConfig().getDouble("below_name_distance");
		if (Math.abs(configured - VANILLA_BELOW_NAME_DISTANCE) <= ReachLogic.EPS) {
			return vanillaDistance;
		}
		return configured;
	}

	/**
	 * Returns squared sneaking name-tag cutoff for {@code LivingEntityRenderer.shouldShowName}.
	 * Only expands above vanilla 32.0 blocks when local player raises {@code name_tag_distance > 64.0};
	 * values {@code <= 64.0} keep vanilla 32.0 here and let {@code extractNameTags} clamp downward cleanly.
	 */
	public static double getEffectiveSneakNameTagDistSqr() {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return VANILLA_SNEAK_NAME_TAG_DISTANCE * VANILLA_SNEAK_NAME_TAG_DISTANCE;
		}
		double configured = ClientConfigBridge.getConfig().getDouble("name_tag_distance");
		if (configured <= VANILLA_NAME_TAG_DISTANCE + ReachLogic.EPS) {
			return VANILLA_SNEAK_NAME_TAG_DISTANCE * VANILLA_SNEAK_NAME_TAG_DISTANCE;
		}
		double scaled = VANILLA_SNEAK_NAME_TAG_DISTANCE * (configured / VANILLA_NAME_TAG_DISTANCE);
		return scaled * scaled;
	}
}
