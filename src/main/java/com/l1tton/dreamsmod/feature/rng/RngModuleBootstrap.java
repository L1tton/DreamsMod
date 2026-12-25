package com.l1tton.dreamsmod.feature.rng;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Common bootstrap for the {@code rng} module ("1.4 Independent Probability Modifiers").
 * Invoked once during {@code DreamsMod.onInitialize()}.
 */
public final class RngModuleBootstrap {
	private RngModuleBootstrap() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> EndermanSpawnScaler.clearCache());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> EndermanSpawnScaler.clearCache());
	}
}
