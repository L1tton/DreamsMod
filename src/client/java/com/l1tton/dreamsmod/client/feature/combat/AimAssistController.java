package com.l1tton.dreamsmod.client.feature.combat;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 1.3 Aim Modification: render-frame second-order smooth angular velocity + acceleration aim assist.
 *
 * <p>Hooked from {@code MouseHandler.turnPlayer(double mousea)} where {@code mousea} is frame delta
 * time in seconds. Applies increments through {@code player.turn(stepYaw / 0.15, stepPitch / 0.15)}
 * matching {@code Entity.turn}'s {@code 0.15F} multiplier so high-refresh interpolation stays silky.
 */
public final class AimAssistController {
	/** Built-in proportional stiffness constant (s^-1) mapping angular error to desired angular speed. */
	private static final double STIFFNESS = 8.0;
	/** Max frame delta clamp (seconds) to prevent GC-stall / alt-tab instant head-snaps. */
	private static final double MAX_DT_SECONDS = 0.05;
	/** Extra pre-aim search buffer beyond current weapon effective reach (blocks). */
	private static final double RANGE_BUFFER = 1.5;

	private static double velYaw = 0.0;
	private static double velPitch = 0.0;

	private AimAssistController() {
	}

	public static void reset() {
		velYaw = 0.0;
		velPitch = 0.0;
	}

	public static void onTurnPlayer(Minecraft minecraft, double deltaTimeSeconds) {
		if (minecraft == null || !ClientConfigBridge.isFunctionalityEnabled()) {
			reset();
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		if (!cfg.getBool("aim_on")) {
			reset();
			return;
		}

		LocalPlayer player = minecraft.player;
		if (player == null
			|| minecraft.level == null
			|| minecraft.gui.screen() != null
			|| minecraft.gui.overlay() != null
			|| minecraft.isPaused()
			|| !player.isAlive()
			|| player.isSpectator()) {
			reset();
			return;
		}

		double dt = Math.clamp(deltaTimeSeconds, 0.0, MAX_DT_SECONDS);
		if (dt <= 0.0) {
			return;
		}

		ItemStack heldItem = player.getMainHandItem();
		AttackRange attackRange = player.getAttackRangeWith(heldItem);
		double maxRange = Math.max(player.entityInteractionRange(), attackRange.effectiveMaxRange(player)) + RANGE_BUFFER;
		double maxRangeSq = maxRange * maxRange;

		double fovHalfAngle = cfg.getDouble("aim_fov");
		String targetMode = cfg.getCycle("aim_target");

		Vec3 eyePos = player.getEyePosition();
		Vec3 lookVec = player.getLookAngle().normalize();

		AABB searchBox = player.getBoundingBox().inflate(maxRange);
		List<Entity> candidates = minecraft.level.getEntities(
			player,
			searchBox,
			e -> AimTargetFilter.isValidTarget(player, e, targetMode)
		);

		double bestConeAngle = Double.MAX_VALUE;
		double bestDiffYaw = 0.0;
		double bestDiffPitch = 0.0;
		boolean found = false;

		for (Entity target : candidates) {
			AABB bb = target.getBoundingBox();
			if (bb.distanceToSqr(eyePos) > maxRangeSq) {
				continue;
			}

			Vec3 aimPoint = resolveVisibleAimPoint(player, eyePos, target, bb);
			if (aimPoint == null) {
				continue;
			}

			double dx = aimPoint.x - eyePos.x;
			double dy = aimPoint.y - eyePos.y;
			double dz = aimPoint.z - eyePos.z;
			double totalDistSq = dx * dx + dy * dy + dz * dz;
			if (totalDistSq < 1.0E-8) {
				continue;
			}

			double totalDist = Math.sqrt(totalDistSq);
			double dot = Math.clamp((dx * lookVec.x + dy * lookVec.y + dz * lookVec.z) / totalDist, -1.0, 1.0);
			double coneAngleDeg = Math.toDegrees(Math.acos(dot));
			if (coneAngleDeg > fovHalfAngle || coneAngleDeg >= bestConeAngle) {
				continue;
			}

			double horizDist = Math.sqrt(dx * dx + dz * dz);
			double targetYaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
			double targetPitch = -Math.toDegrees(Math.atan2(dy, horizDist));

			bestConeAngle = coneAngleDeg;
			bestDiffYaw = Mth.wrapDegrees(targetYaw - player.getYRot());
			bestDiffPitch = Math.clamp(targetPitch, -90.0, 90.0) - player.getXRot();
			found = true;
		}

		if (!found) {
			reset();
			return;
		}

		double maxSpeed = cfg.getDouble("aim_spd");
		double maxAccel = cfg.getDouble("aim_acc");

		double desiredVelYaw = Math.clamp(bestDiffYaw * STIFFNESS, -maxSpeed, maxSpeed);
		double desiredVelPitch = Math.clamp(bestDiffPitch * STIFFNESS, -maxSpeed, maxSpeed);

		double maxDeltaVel = maxAccel * dt;
		velYaw = moveTowards(velYaw, desiredVelYaw, maxDeltaVel);
		velPitch = moveTowards(velPitch, desiredVelPitch, maxDeltaVel);

		double stepYaw = velYaw * dt;
		double stepPitch = velPitch * dt;

		// Prevent overshoot oscillation when already nearly aligned with the target
		if (Math.abs(stepYaw) > Math.abs(bestDiffYaw) && Math.signum(stepYaw) == Math.signum(bestDiffYaw)) {
			stepYaw = bestDiffYaw;
			velYaw = 0.0;
		}
		if (Math.abs(stepPitch) > Math.abs(bestDiffPitch) && Math.signum(stepPitch) == Math.signum(bestDiffPitch)) {
			stepPitch = bestDiffPitch;
			velPitch = 0.0;
		}

		if (Math.abs(stepYaw) > 1.0E-6 || Math.abs(stepPitch) > 1.0E-6) {
			// Entity.turn(xo, yo) multiplies both inputs by 0.15F and updates yRotO/xRotO synchronously
			player.turn(stepYaw / 0.15, stepPitch / 0.15);
		}
	}

	private static @Nullable Vec3 resolveVisibleAimPoint(LocalPlayer player, Vec3 eyePos, Entity target, AABB bb) {
		double cx = (bb.minX + bb.maxX) * 0.5;
		double cz = (bb.minZ + bb.maxZ) * 0.5;
		double height = bb.maxY - bb.minY;
		double pad = Math.min(0.15, height * 0.2);
		double clampedY = Math.clamp(eyePos.y, bb.minY + pad, bb.maxY - pad);

		Vec3 primary = new Vec3(cx, clampedY, cz);
		if (hasUnobstructedLine(player, eyePos, primary)) {
			return primary;
		}

		// Fallback to target eye height for targets partially peeking over half-slabs / cover
		Vec3 eyeFallback = new Vec3(cx, target.getEyeY(), cz);
		if (Math.abs(eyeFallback.y - primary.y) > 0.05 && hasUnobstructedLine(player, eyePos, eyeFallback)) {
			return eyeFallback;
		}
		return null;
	}

	private static boolean hasUnobstructedLine(LocalPlayer player, Vec3 from, Vec3 to) {
		if (from.distanceToSqr(to) > 128.0 * 128.0) {
			return false;
		}
		return player.level()
			.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
			.getType() == HitResult.Type.MISS;
	}

	private static double moveTowards(double current, double target, double maxDelta) {
		double diff = target - current;
		if (Math.abs(diff) <= maxDelta) {
			return target;
		}
		return current + Math.signum(diff) * maxDelta;
	}
}
