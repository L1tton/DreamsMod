package com.l1tton.dreamsmod.feature.evidence;

import com.l1tton.dreamsmod.state.TargetPlayerManager;

/**
 * Common bootstrap for the {@code evidence} module.
 * Invoked once during {@code DreamsMod.onInitialize()}.
 */
public final class EvidenceModuleBootstrap {
	private EvidenceModuleBootstrap() {
	}

	public static void init() {
		// Reset per-player hysteresis if player state changes (e.g. respawn or target removal)
		TargetPlayerManager.registerPlayerStateListener(player -> {
			if (!TargetPlayerManager.isEffectiveTarget(player) && player instanceof ContainerCloseTrackerDuck duck) {
				duck.dreamsmod$setCloseSession(null);
				duck.dreamsmod$setInEndSpikeZone(false);
			}
		});
	}
}
