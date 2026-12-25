package com.l1tton.dreamsmod.feature.evidence;

import it.unimi.dsi.fastutil.HashCommon;
import java.security.SecureRandom;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Common-safe volatile state holder for coordinate anti-cracking (Evidence 2.1).
 *
 * Strictly zero {@code net.minecraft.client.*} imports so common mixins
 * ({@code BlockBehaviour$BlockStateBase.getOffset/getSeed}, {@code Biome.getGrassColor})
 * remain 100% safe on dedicated servers and SectionCompiler background threads.
 * On dedicated servers {@code active} permanently remains {@code false}.
 */
public final class CoordShieldState {
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private static volatile boolean active = false;
	private static volatile boolean skipCollisionBlocks = true;
	private static volatile long sessionSalt = nextNonZeroSalt();
	private static volatile double swampOffsetX = deriveSwampOffset(sessionSalt, 0x9E3779B97F4A7C15L);
	private static volatile double swampOffsetZ = deriveSwampOffset(sessionSalt, 0xBF58476D1CE4E5B9L);

	private CoordShieldState() {
	}

	public static boolean isActive() {
		return active;
	}

	public static boolean shouldSkipCollisionBlocks() {
		return skipCollisionBlocks;
	}

	public static long sessionSalt() {
		return sessionSalt;
	}

	public static double swampOffsetX() {
		return swampOffsetX;
	}

	public static double swampOffsetZ() {
		return swampOffsetZ;
	}

	public static void rotateSessionSalt() {
		long next = nextNonZeroSalt();
		sessionSalt = next;
		swampOffsetX = deriveSwampOffset(next, 0x9E3779B97F4A7C15L);
		swampOffsetZ = deriveSwampOffset(next, 0xBF58476D1CE4E5B9L);
	}

	public static void updateFromClient(boolean shieldActive, boolean multiplayerOrPublished) {
		active = shieldActive;
		skipCollisionBlocks = multiplayerOrPublished;
	}

	public static void reset() {
		active = false;
		skipCollisionBlocks = true;
	}

	/**
	 * Determines whether {@code BlockStateBase.getOffset(BlockPos)} should return {@code Vec3.ZERO}.
	 * In solo singleplayer all 39 offset blocks are zeroed; in published LAN / multiplayer worlds
	 * the 3 collision-bearing blocks ({@code bamboo}, {@code pointed_dripstone}, {@code sulfur_spike})
	 * are skipped to avoid cross-client collision desync / {@code moved wrongly!} rubberbanding.
	 */
	public static boolean shouldSuppressOffset(BlockState state) {
		if (!active) {
			return false;
		}
		if (skipCollisionBlocks && isCollisionOffsetBlock(state)) {
			return false;
		}
		return true;
	}

	public static boolean isCollisionOffsetBlock(BlockState state) {
		return state.is(Blocks.BAMBOO)
			|| state.is(Blocks.POINTED_DRIPSTONE)
			|| state.is(Blocks.SULFUR_SPIKE);
	}

	public static long mixBlockSeed(long vanillaSeed) {
		return HashCommon.mix(vanillaSeed ^ sessionSalt);
	}

	private static long nextNonZeroSalt() {
		long value = SECURE_RANDOM.nextLong();
		return value == 0L ? 0x517CC1B727220A95L : value;
	}

	private static double deriveSwampOffset(long salt, long laneMix) {
		long mixed = HashCommon.mix(salt ^ laneMix);
		double magnitude = 16384.0 + (double) (Math.floorMod(mixed, 65536L));
		return (mixed < 0L) ? -magnitude : magnitude;
	}
}
