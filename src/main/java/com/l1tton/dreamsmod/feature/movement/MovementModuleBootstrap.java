package com.l1tton.dreamsmod.feature.movement;

import com.l1tton.dreamsmod.state.TargetPlayerManager;

/**
 * Common bootstrap for the {@code move-combat} module.
 * Invoked once during {@code DreamsMod.onInitialize()}.
 */
public final class MovementModuleBootstrap {
	private MovementModuleBootstrap() {
	}

	public static void init() {
		TargetPlayerManager.registerPlayerStateListener(MovementAttributeApplier::syncPlayerAttributes);
	}
}
