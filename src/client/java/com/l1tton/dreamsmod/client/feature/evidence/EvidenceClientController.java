package com.l1tton.dreamsmod.client.feature.evidence;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import com.l1tton.dreamsmod.network.TriggerVisualJumpPayload;
import java.security.SecureRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

/**
 * Central client controller for Evidence Hiding (2.1, 2.3, 2.4, 2.5.5, 2.6.4).
 * Manages CoordShieldState volatile sync + 26.4 chunk/tint/map/border refresh,
 * Cloud & Glint independent virtual clock offsets, S2C TriggerVisualJumpPayload handling,
 * and compact F3 Yaw unwind signaling.
 */
public final class EvidenceClientController {
	public static final String COORD_SHIELD_ON = "开启屏蔽";
	public static final String CLOUD_NORMAL = "正常";
	public static final String CLOUD_DISABLED = "关闭移动";
	public static final String CLOUD_BACKWARD = "向后移动";
	public static final String GLINT_NORMAL = "正常";
	public static final String GLINT_DISABLED = "关闭光效";
	public static final String GLINT_JUMP = "突然变化";

	private static final SecureRandom RANDOM = new SecureRandom();

	private static volatile boolean lastShieldActive = false;
	private static volatile boolean lastSkipCollision = true;

	private static volatile long virtualCloudTickOffset = 0L;
	private static volatile long virtualGlintMillisOffset = 0L;
	private static volatile int secondTickAccumulator = 0;

	private static volatile boolean f3YawResetRequested = false;

	private EvidenceClientController() {
	}

	public static void onWorldJoin() {
		CoordShieldState.rotateSessionSalt();
		virtualCloudTickOffset = 0L;
		virtualGlintMillisOffset = 0L;
		secondTickAccumulator = 0;
		f3YawResetRequested = true;
		HudClockState.reset();
		syncCoordShieldState();
	}

	public static void onWorldDisconnect() {
		CoordShieldState.reset();
		lastShieldActive = false;
		lastSkipCollision = true;
		virtualCloudTickOffset = 0L;
		virtualGlintMillisOffset = 0L;
		secondTickAccumulator = 0;
		f3YawResetRequested = true;
		HudClockState.reset();
	}

	/**
	 * Synchronizes common-safe {@link CoordShieldState} volatile flags from local client auth & config,
	 * triggering an immediate chunk/tint/map/world-border refresh whenever the effective state changes.
	 */
	public static void syncCoordShieldState() {
		boolean authorized = ClientConfigBridge.isFunctionalityEnabled();
		if (!authorized) {
			virtualCloudTickOffset = 0L;
			virtualGlintMillisOffset = 0L;
			secondTickAccumulator = 0;
			HudClockState.resetVirtualClocks();
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean shieldActive = authorized && COORD_SHIELD_ON.equals(cfg.getCycle("coord_shield"));

		boolean skipCollision = ClientConfigBridge.isMultiplayerOrPublished();
		Minecraft mc = Minecraft.getInstance();
		if (mc != null) {
			if (!mc.isLocalServer()) {
				skipCollision = true;
			} else {
				IntegratedServer sp = mc.getSingleplayerServer();
				if (sp != null && sp.isPublished()) {
					skipCollision = true;
				}
			}
		}

		CoordShieldState.updateFromClient(shieldActive, skipCollision);

		boolean changed = (shieldActive != lastShieldActive)
			|| (shieldActive && skipCollision != lastSkipCollision);
		lastShieldActive = shieldActive;
		lastSkipCollision = skipCollision;
		if (changed) {
			refreshVisualCaches();
		}
	}

	/**
	 * Zero-restart MC 26.4 cache invalidation when toggling Coordinate Anti-Cracking:
	 * - {@code levelExtractor.allChanged()} clears BlockTintCaches & invalidates compiled chunk geometry
	 * - {@code getMapTextureManager().resetData()} re-uploads ceiling noise maps without touching server saves
	 * - {@code levelRenderer.worldBorderRenderer().invalidate()} rebuilds world border UV buffer
	 */
	public static void refreshVisualCaches() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		Runnable task = () -> {
			if (mc.level == null) {
				return;
			}
			if (mc.levelExtractor != null) {
				mc.levelExtractor.allChanged();
			}
			if (mc.getMapTextureManager() != null) {
				mc.getMapTextureManager().resetData();
			}
			if (mc.levelRenderer != null && mc.levelRenderer.worldBorderRenderer() != null) {
				mc.levelRenderer.worldBorderRenderer().invalidate();
			}
		};
		if (mc.isSameThread()) {
			task.run();
		} else {
			mc.execute(task);
		}
	}

	public static void onEndClientTick(Minecraft mc) {
		if (mc.level == null || mc.isPaused()) {
			return;
		}
		// Keep CoordShieldState aligned if player opened singleplayer world to LAN mid-session
		syncCoordShieldState();

		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return;
		}
		secondTickAccumulator++;
		if (secondTickAccumulator < 20) {
			return;
		}
		secondTickAccumulator = 0;

		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();

		// 2.3 Cloud movement: Backward mode rolls once per second (Dream default 12%/s -> +200..1200 ticks)
		if (CLOUD_BACKWARD.equals(cfg.getCycle("cloud_mode"))) {
			double prob = Math.clamp(cfg.getDouble("cloud_freq") / 100.0, 0.0, 1.0);
			if (prob > 0.0 && RANDOM.nextDouble() < prob) {
				jumpCloudsOnce();
			}
		}

		// 2.4 Enchantment glint: Sudden Jump mode rolls once per second (Dream default 15%/s -> +7000..45000 ms)
		if (GLINT_JUMP.equals(cfg.getCycle("glint_mode"))) {
			double prob = Math.clamp(cfg.getDouble("glint_freq") / 100.0, 0.0, 1.0);
			if (prob > 0.0 && RANDOM.nextDouble() < prob) {
				jumpGlintOnce();
			}
		}
	}

	/**
	 * Handles S2C {@link TriggerVisualJumpPayload} fired on Evidence 2.5 container close anomalies.
	 * Triggers independent one-shot jumps even when 2.2~2.4 are set to Normal; skips ONLY when explicitly Disabled.
	 */
	public static void handleVisualJump(TriggerVisualJumpPayload payload) {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();

		if (payload.jumpVisuals()) {
			if (!HudClockState.MODE_DISABLED.equals(cfg.getCycle("hud_mode"))) {
				HudClockState.triggerExternalJump();
			}
			if (!CLOUD_DISABLED.equals(cfg.getCycle("cloud_mode"))) {
				jumpCloudsOnce();
			}
			if (!GLINT_DISABLED.equals(cfg.getCycle("glint_mode"))) {
				jumpGlintOnce();
			}
		}

		if (payload.resetF3Yaw()) {
			f3YawResetRequested = true;
		}
	}

	public static void jumpCloudsOnce() {
		virtualCloudTickOffset += 200L + RANDOM.nextInt(1001);
	}

	public static void jumpGlintOnce() {
		virtualGlintMillisOffset += 7_000L + RANDOM.nextInt(38_001);
	}

	public static boolean isCloudDisabled() {
		return ClientConfigBridge.isFunctionalityEnabled()
			&& CLOUD_DISABLED.equals(ClientConfigBridge.getConfig().getCycle("cloud_mode"));
	}

	public static long getVirtualCloudTickOffset() {
		if (!ClientConfigBridge.isFunctionalityEnabled() || isCloudDisabled()) {
			return 0L;
		}
		return virtualCloudTickOffset;
	}

	public static boolean isGlintDisabled() {
		return ClientConfigBridge.isFunctionalityEnabled()
			&& GLINT_DISABLED.equals(ClientConfigBridge.getConfig().getCycle("glint_mode"));
	}

	public static long getVirtualGlintMillisOffset() {
		if (!ClientConfigBridge.isFunctionalityEnabled() || isGlintDisabled()) {
			return 0L;
		}
		return virtualGlintMillisOffset;
	}

	public static boolean isCompassFakeActive() {
		return ClientConfigBridge.isFunctionalityEnabled()
			&& ClientConfigBridge.getConfig().getBool("compass_fake");
	}

	public static boolean isDreamF3Enabled() {
		return ClientConfigBridge.isFunctionalityEnabled()
			&& ClientConfigBridge.getConfig().getBool("f3_small");
	}

	public static float getDreamF3Scale() {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return 1.0F;
		}
		return Math.clamp(ClientConfigBridge.getConfig().getFloat("f3_scale"), 0.40F, 1.00F);
	}

	public static boolean consumeF3YawResetRequest() {
		if (f3YawResetRequested) {
			f3YawResetRequested = false;
			return true;
		}
		return false;
	}
}
