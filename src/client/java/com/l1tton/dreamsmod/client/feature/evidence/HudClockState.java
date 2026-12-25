package com.l1tton.dreamsmod.client.feature.evidence;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.security.SecureRandom;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Unified 4-mode client visual clock decoupling state for Evidence 2.2 ({@code Hud.extractPlayerHealth}):
 * Covers hunger bar jitter, low-health heart jitter, regeneration heart wave, and drowning empty air bubble wobble.
 * Pure visual layer — never mutates server {@code FoodData} or player health.
 */
public final class HudClockState {
	public static final String MODE_NORMAL = "正常";
	public static final String MODE_DISABLED = "关闭抖动";
	public static final String MODE_TRUE_RANDOM = "真随机抖动";
	public static final String MODE_BACKWARD = "向后抖动";

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final RandomSource FOOD_JITTER_RANDOM = RandomSource.create();

	// True-random mode decoupled seeds & phase salts (defeats Jolt Cracker + CRT phase deduction)
	private static long trueRandomTickSeed = SECURE_RANDOM.nextLong();
	private static int regenWaveTick = SECURE_RANDOM.nextInt(10000);
	private static int foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
	private static int airPhaseSalt = SECURE_RANDOM.nextInt(2);
	private static int lastSeenFoodLevel = -1;

	// Normal / Backward mode virtual clock & close-anomaly one-shot jump state
	private static long virtualHudTickOffset = 0L;
	private static int virtualJitterIndex = 1;
	private static boolean forceJitterThisTick = false;
	private static int externalJumpHoldTicks = 0;
	private static int visualFoodDelta = 0; // bounded zero-mean walk in {-1, 0, +1}

	private HudClockState() {
	}

	public static void reset() {
		trueRandomTickSeed = SECURE_RANDOM.nextLong();
		regenWaveTick = SECURE_RANDOM.nextInt(10000);
		foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
		airPhaseSalt = SECURE_RANDOM.nextInt(2);
		lastSeenFoodLevel = -1;
		virtualHudTickOffset = 0L;
		virtualJitterIndex = 1;
		forceJitterThisTick = false;
		externalJumpHoldTicks = 0;
		visualFoodDelta = 0;
	}

	public static String activeMode() {
		if (!ClientConfigBridge.isClientAuthorized()) {
			return MODE_NORMAL;
		}
		return ClientConfigBridge.getConfig().getCycle("hud_mode");
	}

	public static boolean isDisabled() {
		return MODE_DISABLED.equals(activeMode());
	}

	public static boolean isTrueRandom() {
		return MODE_TRUE_RANDOM.equals(activeMode());
	}

	public static boolean isBackward() {
		return MODE_BACKWARD.equals(activeMode());
	}

	public static long getTrueRandomTickSeed() {
		return trueRandomTickSeed;
	}

	public static int getRegenWaveTick() {
		return regenWaveTick;
	}

	public static int getFoodPhaseSalt() {
		return foodPhaseSalt;
	}

	public static int getAirPhaseSalt() {
		return airPhaseSalt;
	}

	public static long getVirtualHudTickOffset() {
		if (!ClientConfigBridge.isClientAuthorized()) {
			return 0L;
		}
		return virtualHudTickOffset;
	}

	public static int getVirtualJitterIndex() {
		return virtualJitterIndex;
	}

	public static boolean isForceJitterThisTick() {
		return ClientConfigBridge.isClientAuthorized() && forceJitterThisTick;
	}

	public static RandomSource foodJitterRandom() {
		return FOOD_JITTER_RANDOM;
	}

	public static int getDisplayFood(int realFood) {
		if (!ClientConfigBridge.isClientAuthorized()) {
			return realFood;
		}
		if (MODE_BACKWARD.equals(activeMode()) || externalJumpHoldTicks > 0) {
			return Math.clamp(realFood + visualFoodDelta, 0, 20);
		}
		return realFood;
	}

	/**
	 * Invoked once per game tick from {@code Hud.tick()V}.
	 * Guarantees same-tick multi-frame stability across high-refresh-rate frames.
	 */
	public static void onHudTick(@Nullable Player player) {
		trueRandomTickSeed = SECURE_RANDOM.nextLong();
		regenWaveTick = (regenWaveTick + 1) & 0x3FFFFFFF;

		if (player != null) {
			int food = player.getFoodData().getFoodLevel();
			if (food != lastSeenFoodLevel) {
				lastSeenFoodLevel = food;
				foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
			}
		}

		if (!ClientConfigBridge.isClientAuthorized()) {
			forceJitterThisTick = false;
			externalJumpHoldTicks = 0;
			visualFoodDelta = 0;
			return;
		}

		String mode = activeMode();
		if (MODE_DISABLED.equals(mode)) {
			forceJitterThisTick = false;
			externalJumpHoldTicks = 0;
			visualFoodDelta = 0;
			return;
		}

		if (externalJumpHoldTicks > 0) {
			externalJumpHoldTicks--;
			forceJitterThisTick = true;
			return;
		}

		forceJitterThisTick = false;
		if (!MODE_BACKWARD.equals(mode)) {
			visualFoodDelta = 0;
			return;
		}

		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		double p = Math.clamp(cfg.getDouble("hud_freq") / 100.0, 0.0, 1.0);
		double pTick;
		if (p <= 0.5) {
			pTick = 1.0 - Math.pow(1.0 - p, 1.0 / 20.0);
		} else {
			double halfRatePerTick = 1.0 - Math.pow(0.5, 1.0 / 20.0);
			pTick = Mth.lerp((p - 0.5) / 0.5, halfRatePerTick, 1.0);
		}

		if (pTick > 0.0 && (pTick >= 1.0 || SECURE_RANDOM.nextDouble() < pTick)) {
			performBackwardJump(true);
		}
	}

	/**
	 * One-shot external jump triggered by Evidence 2.5.5 container close anomaly S2C packet.
	 * Holds {@code forceJitterThisTick} for 2 ticks so it is never lost between tick/render boundaries.
	 */
	public static void triggerExternalJump() {
		if (!ClientConfigBridge.isClientAuthorized() || isDisabled()) {
			return;
		}
		performBackwardJump(true);
		externalJumpHoldTicks = 2;
	}

	private static void performBackwardJump(boolean walkFoodDelta) {
		forceJitterThisTick = true;
		int step = 1 + SECURE_RANDOM.nextInt(5);
		virtualJitterIndex += step;
		virtualHudTickOffset += step * 47L + SECURE_RANDOM.nextInt(37);
		// Also advance true-random mode clock streams so 2.5.5 close jumps visibly shift
		// regen wave, low-health hearts, and air bubble parity even when hud_mode is True-Random.
		trueRandomTickSeed = SECURE_RANDOM.nextLong();
		regenWaveTick = (regenWaveTick + step * 7) & 0x3FFFFFFF;
		airPhaseSalt ^= 1;
		if (walkFoodDelta) {
			// Zero-mean bounded oscillation: 0 <-> -1 or 0 <-> +1 (never monotonically drains)
			if (visualFoodDelta == 0) {
				visualFoodDelta = SECURE_RANDOM.nextBoolean() ? 1 : -1;
			} else {
				visualFoodDelta = 0;
			}
		}
	}
}
