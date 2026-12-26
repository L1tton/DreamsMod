package com.l1tton.dreamsmod.client.feature.combat;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;

/**
 * 1.3 Attack Modification: client tick auto-attack supporting off / on / full-charge-only modes
 * and 26.4 {@link PiercingWeapon} ({@code Action.STAB}) spear target pre-validation.
 *
 * <p>Hooked in {@code Minecraft.tick()} right after {@code handleKeybinds()} (L1824).
 */
public final class AutoAttackController {
	/** Minimum tick interval in non-full-charge mode to prevent 20 CPS zero-charge chip spam. */
	private static final int NON_FULL_COOLDOWN_TICKS = 3;

	private static int nonFullCooldownTicks = 0;

	private AutoAttackController() {
	}

	public static void reset() {
		nonFullCooldownTicks = 0;
	}

	public static void onPostHandleKeybinds(Minecraft minecraft) {
		if (nonFullCooldownTicks > 0) {
			nonFullCooldownTicks--;
		}

		if (minecraft == null || !ClientConfigBridge.isFunctionalityEnabled()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String mode = cfg.getCycle("auto_atk");
		if ("关闭".equals(mode)) {
			return;
		}

		LocalPlayer player = minecraft.player;
		if (player == null
			|| minecraft.level == null
			|| minecraft.gameMode == null
			|| minecraft.isPaused()
			|| minecraft.gui.screen() != null
			|| minecraft.gui.overlay() != null
			|| !player.isAlive()
			|| player.isSpectator()
			|| player.isUsingItem()
			|| player.isHandsBusy()
			|| minecraft.missTime > 0
			|| minecraft.gameMode.isDestroying()) {
			return;
		}

		ItemStack heldItem = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!heldItem.isItemEnabled(minecraft.level.enabledFeatures())) {
			return;
		}
		// Respect 26.4 MINIMUM_ATTACK_CHARGE (e.g. spears)
		if (player.cannotAttackWithItem(heldItem, 0)) {
			return;
		}

		boolean fullChargeOnly = "仅满蓄力时".equals(mode);
		if (fullChargeOnly) {
			if (player.getAttackStrengthScale(0.0F) < 1.0F) {
				return;
			}
		} else if (nonFullCooldownTicks > 0) {
			return;
		}

		String targetMode = cfg.getCycle("aim_target");
		PiercingWeapon piercingWeapon = heldItem.get(DataComponents.PIERCING_WEAPON);
		if (piercingWeapon != null) {
			// 26.4 Spear branch: Minecraft.startAttack() unconditionally sends Action.STAB without checking hitResult,
			// so mirror server-side PiercingWeapon.attack raycast (ClipContext.Block.COLLIDER) before firing.
			// Smooth orientation was already synced during render-frame turnPlayer + previous tick's sendChanges().
			if (!hasValidPiercingTarget(player, heldItem, targetMode, fullChargeOnly)) {
				return;
			}
		} else {
			if (!(minecraft.hitResult instanceof EntityHitResult entityHit)) {
				return;
			}
			Entity target = entityHit.getEntity();
			if (!AimTargetFilter.isValidTarget(player, target, targetMode)) {
				return;
			}
			AttackRange customItemRange = heldItem.get(DataComponents.ATTACK_RANGE);
			if (customItemRange != null && !customItemRange.isInRange(player, entityHit.getLocation())) {
				return;
			}
			if (!fullChargeOnly && target instanceof LivingEntity living && living.hurtTime > 1) {
				return;
			}
		}

		minecraft.startAttack();
		if (!fullChargeOnly) {
			nonFullCooldownTicks = NON_FULL_COOLDOWN_TICKS;
		}
	}

	private static boolean hasValidPiercingTarget(
		LocalPlayer player, ItemStack heldItem, String targetMode, boolean fullChargeOnly
	) {
		AttackRange attackRange = player.getAttackRangeWith(heldItem);
		Collection<EntityHitResult> hits = ProjectileUtil.getHitEntitiesAlong(
			player,
			attackRange,
			e -> PiercingWeapon.canHitEntity(player, e) && AimTargetFilter.isValidTarget(player, e, targetMode),
			ClipContext.Block.COLLIDER
		).map(blockHit -> List.<EntityHitResult>of(), entities -> entities);

		if (hits.isEmpty()) {
			return false;
		}
		if (fullChargeOnly) {
			return true;
		}
		for (EntityHitResult hit : hits) {
			Entity entity = hit.getEntity();
			if (!(entity instanceof LivingEntity living) || living.hurtTime <= 1) {
				return true;
			}
		}
		return false;
	}
}
