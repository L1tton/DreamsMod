package com.l1tton.dreamsmod.client.feature.combat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * Unified target eligibility filter shared by both smooth aim assist and auto-attack.
 * Guarantees mount-graph exclusion ({@code !player.isPartOfSameEntityGraph(target)}) so players
 * never lock onto or stab their own horse, boat, or nautilus.
 */
public final class AimTargetFilter {
	private AimTargetFilter() {
	}

	public static boolean isValidTarget(LocalPlayer player, Entity target, String targetMode) {
		if (player == null || target == null || target == player) {
			return false;
		}
		if (!target.isAlive() || target.isRemoved() || target.isSpectator()) {
			return false;
		}
		// Prevent locking onto or stabbing own ridden mount / vehicle / passengers
		if (player.isPartOfSameEntityGraph(target)) {
			return false;
		}
		if (target instanceof Player otherPlayer && !player.canHarmPlayer(otherPlayer)) {
			return false;
		}

		return switch (targetMode) {
			case "其他玩家" -> target instanceof Player;
			case "生物" -> (target instanceof Mob || target instanceof EnderDragonPart) && !(target instanceof ArmorStand);
			case "全部实体" -> target.isAttackable();
			default -> target instanceof Player;
		};
	}
}
