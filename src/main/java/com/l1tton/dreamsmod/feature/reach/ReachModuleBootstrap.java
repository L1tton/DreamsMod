package com.l1tton.dreamsmod.feature.reach;

import com.l1tton.dreamsmod.state.TargetPlayerManager;

/**
 * Common bootstrap owned by the {@code reach} module.
 * Registers transient attribute synchronization on login, respawn, config sync, and target changes.
 */
public final class ReachModuleBootstrap {
	private ReachModuleBootstrap() {
	}

	public static void init() {
		TargetPlayerManager.registerPlayerStateListener(ReachAttributeSync::syncAttributes);
	}
}
