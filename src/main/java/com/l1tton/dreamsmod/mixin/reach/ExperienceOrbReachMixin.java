package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbReachMixin {
	@Shadow
	private @Nullable Player followingPlayer;

	/**
	 * Synchronously scales all three coupled XP orb distances (unlock squared distance, target player scan radius,
	 * and attraction falloff denominator) per player so non-target hunters remain strictly at vanilla 8.0 blocks.
	 */
	@Inject(method = "followNearbyPlayer", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customXpFollow(CallbackInfo ci) {
		ExperienceOrb self = (ExperienceOrb) (Object) this;
		if (!ReachLogic.anyPlayerHasCustomXpFollowRange(self.level(), this.followingPlayer)) {
			return;
		}
		ci.cancel();

		boolean needsRescan = this.followingPlayer == null
			|| this.followingPlayer.isRemoved()
			|| this.followingPlayer.isSpectator()
			|| this.followingPlayer.isDeadOrDying();
		if (!needsRescan) {
			double curRange = ReachLogic.getXpFollowRange(this.followingPlayer);
			if (curRange <= 0.0 || this.followingPlayer.distanceToSqr(self) > curRange * curRange) {
				needsRescan = true;
			}
		}

		if (needsRescan) {
			Player nearest = null;
			double bestDistSq = Double.MAX_VALUE;
			for (Player candidate : self.level().players()) {
				if (candidate.isSpectator() || candidate.isDeadOrDying()) {
					continue;
				}
				double range = ReachLogic.getXpFollowRange(candidate);
				if (range <= 0.0) {
					continue;
				}
				double distSq = candidate.distanceToSqr(self);
				if (distSq <= range * range && distSq < bestDistSq) {
					bestDistSq = distSq;
					nearest = candidate;
				}
			}
			this.followingPlayer = nearest;
		}

		if (this.followingPlayer != null) {
			double range = ReachLogic.getXpFollowRange(this.followingPlayer);
			if (range <= 0.0) {
				this.followingPlayer = null;
				return;
			}
			Vec3 delta = new Vec3(
				this.followingPlayer.getX() - self.getX(),
				this.followingPlayer.getY() + this.followingPlayer.getEyeHeight() / 2.0 - self.getY(),
				this.followingPlayer.getZ() - self.getZ()
			);
			double lengthSq = delta.lengthSqr();
			double power = 1.0 - Math.sqrt(lengthSq) / range;
			if (power > 0.0) {
				self.addDeltaMovement(delta.normalize().scale(power * power * 0.1));
			}
		}
	}
}
