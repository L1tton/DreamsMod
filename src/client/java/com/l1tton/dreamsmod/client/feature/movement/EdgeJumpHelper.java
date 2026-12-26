package com.l1tton.dreamsmod.client.feature.movement;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

/**
 * 1.1 Dream #2: Coyote-tick exact block-edge automatic jumping.
 *
 * <p>Invoked from {@code LocalPlayer.applyInput()} {@code @At("TAIL")} (after creative double-tap
 * flight toggle at L863-885, elytra rising-edge check at L887-889, and vanilla
 * {@code this.jumping = this.input.keyPresses.jump()} at L729, and before {@code LivingEntity.aiStep()}
 * checks {@code isImmobile()} and executes {@code jumpFromGround()}).
 */
public final class EdgeJumpHelper {
	/** Matches Player.maybeBackOffFromEdge micro-step; safe even across 1-block parkour gaps. */
	private static final double FORWARD_PROBE_STEP = 0.05;

	private EdgeJumpHelper() {
	}

	public static boolean shouldTriggerEdgeJump(LocalPlayer player) {
		if (player == null || !ClientConfigBridge.isFunctionalityEnabled()) {
			return false;
		}
		if (!ClientConfigBridge.getConfig().getBool("edge_jump")) {
			return false;
		}
		// Already pressing jump -> vanilla jump handles it (don't interfere)
		if (player.input.keyPresses.jump()) {
			return false;
		}
		// Exclude creative flying, riding, airborne, sneaking, liquids, climbing, gliding, swimming, sleeping
		if (player.getAbilities().flying
			|| player.isPassenger()
			|| !player.onGround()
			|| player.isShiftKeyDown()
			|| player.isInLiquid()
			|| player.onClimbable()
			|| player.isFallFlying()
			|| player.isSwimming()
			|| player.isSleeping()) {
			return false;
		}

		// Require active directional key input (never trigger from residual drift velocity)
		Vec2 moveVec = player.input.getMoveVector();
		float moveLenSq = moveVec.lengthSquared();
		if (moveLenSq <= 1.0E-5F) {
			return false;
		}

		// 1) Coyote-tick overhang check at (0, 0): entire AABB is off the block while still onGround()
		float maxUpStep = player.maxUpStep();
		if (!player.canFallAtLeast(0.0, 0.0, maxUpStep)) {
			return false;
		}

		// 2) Micro-step forward probe along intended horizontal movement direction:
		// prevents jumping off the cliff if the player is pressing back to retreat onto the ledge.
		float len = Mth.sqrt(moveLenSq);
		double nx = moveVec.x / len;
		double nz = moveVec.y / len;
		float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
		float sin = Mth.sin(yawRad);
		float cos = Mth.cos(yawRad);
		// Exact Entity.getInputVector horizontal rotation convention (Entity.java:1800-1802)
		double dirX = nx * cos - nz * sin;
		double dirZ = nz * cos + nx * sin;

		return player.canFallAtLeast(dirX * FORWARD_PROBE_STEP, dirZ * FORWARD_PROBE_STEP, maxUpStep);
	}
}
