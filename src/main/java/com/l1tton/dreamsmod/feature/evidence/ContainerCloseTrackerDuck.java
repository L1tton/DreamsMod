package com.l1tton.dreamsmod.feature.evidence;

import org.jspecify.annotations.Nullable;

/**
 * Duck interface implemented on {@code ServerPlayer} to hold per-player evidence state
 * (container close rollback session and End obsidian pillar XP reset hysteresis).
 */
public interface ContainerCloseTrackerDuck {
	CloseAnomalyTracker.@Nullable CloseAnomalySession dreamsmod$getCloseSession();

	void dreamsmod$setCloseSession(CloseAnomalyTracker.@Nullable CloseAnomalySession session);

	CloseAnomalyTracker.@Nullable CloseAnomalySession dreamsmod$takeCloseSession();

	boolean dreamsmod$isInEndSpikeZone();

	void dreamsmod$setInEndSpikeZone(boolean inZone);
}
