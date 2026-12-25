package com.l1tton.dreamsmod.feature.rng;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Duck interface injected into {@code EyeOfEnder}, which extends {@code Entity} directly
 * and has no vanilla owner/thrower field in MC 26.4.
 */
public interface EyeOfEnderThrowerHolder {
	void dreamsmod$setThrower(@Nullable UUID throwerUuid);

	@Nullable UUID dreamsmod$getThrower();
}
