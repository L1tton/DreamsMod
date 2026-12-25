package com.l1tton.dreamsmod.feature.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Dual-side, zero-client-import helper for resolving per-player movement config.
 * Strictly returns {@code null} for all non-target players (hunters) and non-player entities.
 */
public final class MovementConfigHelper {
	public static final double EPSILON = 1.0E-6;

	private MovementConfigHelper() {
	}

	public static @Nullable PlayerDreamsConfig configOrNull(@Nullable Entity entity) {
		if (!(entity instanceof Player player)) {
			return null;
		}
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return null;
		}
		return TargetPlayerManager.getEffectiveConfig(player);
	}

	public static boolean differs(double value, double vanilla) {
		return Math.abs(value - vanilla) > EPSILON;
	}
}
