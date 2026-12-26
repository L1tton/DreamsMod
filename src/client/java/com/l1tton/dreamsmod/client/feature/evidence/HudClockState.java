package com.l1tton.dreamsmod.client.feature.evidence;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.security.SecureRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Unified 4-mode client visual clock decoupling state for Evidence 2.2 ({@code Hud.extractPlayerHealth}):
 * Covers hunger bar jitter, low-health heart jitter, regeneration heart wave, and drowning empty air bubble wobble.
 * Pure visual layer — never mutates server {@code FoodData} or player health.
 *
 * <p>Faithfully reproduces JoltCracker cut-point evidence:
 * <ul>
 *   <li>Low/mid-frequency Backward mode ({@code hud_freq <= 50%}, Dream default {@code 15%}) and 2.5.5 container-close
 *       jumps perform pure deterministic future {@code Hud.tickCount} phase jumps (+200..2400 ticks, non-multiple of
 *       current hunger period) without forcing an unnatural hard-jolt on frame 0 or at full saturation.</li>
 *   <li>High-frequency overdrive ({@code hud_freq > 50%..100%}) smoothly ramps up to every-tick jumps aligned onto
 *       future divisible ticks ({@code effectiveTick % period == 0}) and relaxes the saturation gate so dragging the
 *       slider high visibly shakes the hunger bar continuously using genuine future {@code effectiveTick * 312871L} patterns.</li>
 *   <li>Half-shank visual food delta ({@code visualFoodDelta} in {@code {-1, 0, +1}}, returning to 0 first) triggers on
 *       ~12% of normal/close jumps (scaling up with overdrive in {@code > 50%}).</li>
 * </ul>
 */
public final class HudClockState {
	public static final String MODE_NORMAL = "正常";
	public static final String MODE_DISABLED = "关闭抖动";
	public static final String MODE_TRUE_RANDOM = "真随机抖动";
	public static final String MODE_BACKWARD = "向后抖动";

	private static final long CUT_JUMP_MIN_TICKS = 200L;
	private static final int CUT_JUMP_SPAN_TICKS = 2201; // 200..2400 inclusive
	private static final double BASE_FOOD_DELTA_CHANCE = 0.12;
	private static final double MAX_OVERDRIVE_FOOD_DELTA_CHANCE = 0.50;
	private static final int NON_BACKWARD_FOOD_DELTA_HOLD_TICKS = 40;

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	// True-random mode decoupled seeds & phase salts (defeats Jolt Cracker + CRT phase deduction)
	private static volatile long trueRandomTickSeed = SECURE_RANDOM.nextLong();
	private static volatile int regenWaveTick = SECURE_RANDOM.nextInt(10000);
	private static volatile int foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
	private static volatile int airPhaseSalt = SECURE_RANDOM.nextInt(2);
	private static volatile int lastSeenFoodLevel = -1;

	// Deterministic future Hud.tickCount offset shared across all 4 status-bar clocks
	private static volatile long virtualHudTickOffset = 0L;
	// Active ONLY on high-frequency (> 50%) overdrive hit ticks in Backward mode
	private static volatile boolean overdriveJitterThisTick = false;
	// Bounded zero-mean half-shank visual food glitch in {-1, 0, +1}
	private static volatile int visualFoodDelta = 0;
	private static volatile int nonBackwardFoodDeltaTicks = 0;
	private static volatile String lastObservedMode = MODE_NORMAL;

	private HudClockState() {
	}

	public static void reset() {
		trueRandomTickSeed = SECURE_RANDOM.nextLong();
		regenWaveTick = SECURE_RANDOM.nextInt(10000);
		foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
		airPhaseSalt = SECURE_RANDOM.nextInt(2);
		lastSeenFoodLevel = -1;
		virtualHudTickOffset = 0L;
		overdriveJitterThisTick = false;
		visualFoodDelta = 0;
		nonBackwardFoodDeltaTicks = 0;
		lastObservedMode = MODE_NORMAL;
	}

	public static void resetVirtualClocks() {
		virtualHudTickOffset = 0L;
		overdriveJitterThisTick = false;
		visualFoodDelta = 0;
		nonBackwardFoodDeltaTicks = 0;
	}

	public static String activeMode() {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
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
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return 0L;
		}
		return virtualHudTickOffset;
	}

	public static boolean isOverdriveJitterThisTick() {
		return ClientConfigBridge.isFunctionalityEnabled() && overdriveJitterThisTick;
	}

	public static int getVisualFoodDelta() {
		return ClientConfigBridge.isFunctionalityEnabled() ? visualFoodDelta : 0;
	}

	public static int getDisplayFood(int realFood) {
		if (!ClientConfigBridge.isFunctionalityEnabled() || isDisabled()) {
			return realFood;
		}
		return Math.clamp(realFood + visualFoodDelta, 0, 20);
	}

	/**
	 * Invoked once per game tick at the tail of {@code Hud.tick()V} (after {@code this.tickCount++}).
	 * Guarantees same-tick multi-frame stability across high-refresh-rate frames.
	 */
	public static void onHudTick(@Nullable Player player, int hudTickCount) {
		trueRandomTickSeed = SECURE_RANDOM.nextLong();
		regenWaveTick = (regenWaveTick + 1) & 0x3FFFFFFF;

		int realFood = lastSeenFoodLevel >= 0 ? lastSeenFoodLevel : 20;
		if (player != null) {
			realFood = player.getFoodData().getFoodLevel();
			if (realFood != lastSeenFoodLevel) {
				lastSeenFoodLevel = realFood;
				foodPhaseSalt = SECURE_RANDOM.nextInt(100000);
				if (nonBackwardFoodDeltaTicks > 0) {
					visualFoodDelta = 0;
					nonBackwardFoodDeltaTicks = 0;
				}
			}
		}

		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			resetVirtualClocks();
			return;
		}

		String mode = activeMode();
		if (!mode.equals(lastObservedMode)) {
			lastObservedMode = mode;
			overdriveJitterThisTick = false;
			visualFoodDelta = 0;
			nonBackwardFoodDeltaTicks = 0;
			if (MODE_NORMAL.equals(mode)) {
				virtualHudTickOffset = 0L;
			}
		}

		if (MODE_DISABLED.equals(mode)) {
			overdriveJitterThisTick = false;
			visualFoodDelta = 0;
			nonBackwardFoodDeltaTicks = 0;
			return;
		}

		overdriveJitterThisTick = false;

		if (!MODE_BACKWARD.equals(mode)) {
			if (nonBackwardFoodDeltaTicks > 0) {
				nonBackwardFoodDeltaTicks--;
				if (nonBackwardFoodDeltaTicks == 0) {
					visualFoodDelta = 0;
				}
			} else {
				visualFoodDelta = 0;
			}
			return;
		}

		nonBackwardFoodDeltaTicks = 0;
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		double p = Math.clamp(cfg.getDouble("hud_freq") / 100.0, 0.0, 1.0);
		if (p <= 0.0) {
			return;
		}

		if (p <= 0.5) {
			// Low/mid-frequency realistic edit cuts (Dream default 15%/s): pure future Hud.tickCount phase jump
			double pTick = 1.0 - Math.pow(1.0 - p, 1.0 / 20.0);
			if (SECURE_RANDOM.nextDouble() < pTick) {
				maybeWalkVisualFoodDelta(BASE_FOOD_DELTA_CHANCE);
				int period = computePeriod(realFood);
				advanceClockPhaseJump(period);
			}
		} else {
			// High-frequency overdrive (> 50%..100%): smoothly ramp up to continuous every-tick shaking
			// aligned onto authentic future divisible ticks (effectiveTick % period == 0)
			double overdrive = (p - 0.5) / 0.5;
			double halfRatePerTick = 1.0 - Math.pow(0.5, 1.0 / 20.0);
			double pTick = Mth.lerp(overdrive, halfRatePerTick, 1.0);
			if (pTick >= 1.0 || SECURE_RANDOM.nextDouble() < pTick) {
				double deltaChance = Mth.lerp(overdrive, BASE_FOOD_DELTA_CHANCE, MAX_OVERDRIVE_FOOD_DELTA_CHANCE);
				maybeWalkVisualFoodDelta(deltaChance);
				int period = computePeriod(realFood);
				advanceClockToFutureDivisibleTick(hudTickCount, period);
				overdriveJitterThisTick = true;
			}
		}
	}

	/**
	 * One-shot external clock discontinuity triggered by Evidence 2.5.5 container-close S2C packet.
	 * Never forces an unnatural frame-0 hard-jolt at full saturation; shifts the future clock phase instead.
	 */
	public static void triggerExternalJump() {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return;
		}
		String mode = activeMode();
		if (MODE_DISABLED.equals(mode)) {
			return;
		}
		overdriveJitterThisTick = false;

		int realFood = resolveCurrentRealFood();
		boolean walked = maybeWalkVisualFoodDelta(BASE_FOOD_DELTA_CHANCE);
		if (walked && !MODE_BACKWARD.equals(mode)) {
			nonBackwardFoodDeltaTicks = visualFoodDelta != 0 ? NON_BACKWARD_FOOD_DELTA_HOLD_TICKS : 0;
		}
		int period = computePeriod(realFood);

		if (MODE_TRUE_RANDOM.equals(mode)) {
			// True-Random mode: break hunger period phase & jump regen/heart/air streams without forcing full-sat jitter
			rerollFoodPhaseSalt(period);
			trueRandomTickSeed = SECURE_RANDOM.nextLong();
			regenWaveTick = (regenWaveTick + 5 + SECURE_RANDOM.nextInt(19)) & 0x3FFFFFFF;
			airPhaseSalt ^= 1;
		} else {
			// Normal & Backward modes: pure deterministic future Hud.tickCount phase jump (+200..2400 ticks)
			advanceClockPhaseJump(period);
		}
	}

	private static void advanceClockPhaseJump(int period) {
		long delta = CUT_JUMP_MIN_TICKS + SECURE_RANDOM.nextInt(CUT_JUMP_SPAN_TICKS);
		if (period > 1 && Math.floorMod(delta, (long) period) == 0L) {
			delta += 1L + SECURE_RANDOM.nextInt(period - 1);
		}
		virtualHudTickOffset += delta;
	}

	private static void advanceClockToFutureDivisibleTick(int hudTickCount, int period) {
		long currentEffective = (long) hudTickCount + virtualHudTickOffset;
		long rem = Math.floorMod(currentEffective, (long) period);
		long toNextDivisible = period - rem; // strictly in [1, period]
		long extraCycles = (long) SECURE_RANDOM.nextInt(5) * (long) period;
		virtualHudTickOffset += toNextDivisible + extraCycles;
	}

	private static void rerollFoodPhaseSalt(int period) {
		int prevMod = period > 1 ? Math.floorMod(foodPhaseSalt, period) : 0;
		int nextSalt = SECURE_RANDOM.nextInt(100000);
		if (period > 1 && Math.floorMod(nextSalt, period) == prevMod) {
			nextSalt += 1 + SECURE_RANDOM.nextInt(period - 1);
		}
		foodPhaseSalt = nextSalt;
	}

	private static boolean maybeWalkVisualFoodDelta(double chance) {
		if (SECURE_RANDOM.nextDouble() >= chance) {
			return false;
		}
		// Zero-mean bounded walk in {-1, 0, +1}, prioritizing return to 0
		if (visualFoodDelta != 0) {
			visualFoodDelta = 0;
		} else {
			visualFoodDelta = SECURE_RANDOM.nextBoolean() ? 1 : -1;
		}
		return true;
	}

	private static int computePeriod(int realFood) {
		int displayFood = Math.clamp(realFood + visualFoodDelta, 0, 20);
		return Math.max(1, displayFood * 3 + 1);
	}

	private static int resolveCurrentRealFood() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.player != null) {
			return mc.player.getFoodData().getFoodLevel();
		}
		return lastSeenFoodLevel >= 0 ? lastSeenFoodLevel : 20;
	}
}
