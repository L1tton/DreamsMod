package com.l1tton.dreamsmod.feature.reach;

import com.l1tton.dreamsmod.config.InfDistanceValue;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Pure common-side reach/range logic for DreamsMod (zero {@code net.minecraft.client.*} references).
 * Strictly isolates every modification to authorized target players via {@link TargetPlayerManager}.
 */
public final class ReachLogic {
	public static final double EPS = 1.0E-6;
	public static final double VANILLA_KEEP_BUFFER = 4.0;
	public static final float VANILLA_SPEAR_MIN_REACH = 2.0F;
	public static final float VANILLA_SPEAR_MAX_REACH = 4.5F;
	public static final float VANILLA_PROJECTILE_MARGIN = 0.3F;
	public static final double VANILLA_SWEEP_RANGE = 3.0;
	public static final double VANILLA_MACE_KNOCKBACK_RADIUS = 3.5;
	public static final double VANILLA_PICKUP_RANGE = 1.0;
	public static final double VANILLA_XP_FOLLOW_RANGE = 8.0;
	public static final double VANILLA_FISHING_MAX_DIST = 32.0;
	public static final double VANILLA_BED_REACH = 3.0;
	public static final double VANILLA_BED_MONSTER_RANGE = 8.0;
	public static final double VANILLA_LEASH_ELASTIC = 6.0;
	public static final double VANILLA_LEASH_SNAP = 12.0;
	public static final double VANILLA_PET_TELEPORT = 12.0;
	public static final float VANILLA_CHORUS_DIAMETER = 16.0F;
	public static final double VANILLA_ENDERMAN_STARE = 64.0;
	public static final double VANILLA_ENDERMAN_FREEZE = 16.0;
	public static final double VANILLA_CREEPER_SWELL = 3.0;
	public static final double VANILLA_CREEPER_ABORT = 7.0;
	public static final double VANILLA_PIGLIN_ANGER = 16.0;
	public static final double VANILLA_PIGLIN_GOLD_WALK = 9.0;
	public static final double VANILLA_SPAWNER_RANGE = 16.0;
	public static final double VANILLA_TRIAL_SPAWNER_RANGE = 14.0;
	public static final double VANILLA_VAULT_RANGE = 4.0;

	private ReachLogic() {
	}

	// =========================================================================
	// [04]~[06] Container & Sign Keep-Open Distances
	// =========================================================================

	public static boolean hasCustomBlockKeep(@Nullable Player player) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return false;
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(player).getInfDistance("keep_block");
		return v.infinite() || Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS;
	}

	public static boolean isWithinBlockKeepRange(Player player, BlockPos pos, double vanillaBuffer) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return player.isWithinBlockInteractionRange(pos, vanillaBuffer);
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(player).getInfDistance("keep_block");
		if (v.infinite()) {
			return true;
		}
		if (Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS) {
			return player.isWithinBlockInteractionRange(pos, v.value());
		}
		return player.isWithinBlockInteractionRange(pos, vanillaBuffer);
	}

	public static boolean hasCustomEntityKeep(@Nullable Player player) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return false;
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(player).getInfDistance("keep_entity");
		return v.infinite() || Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS;
	}

	public static boolean isWithinEntityKeepRange(Player player, Entity entity) {
		if (entity.isRemoved()) {
			return false;
		}
		return isWithinEntityKeepRange(player, entity.getBoundingBox());
	}

	public static boolean isWithinEntityKeepRange(Player player, AABB aabb) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return player.isWithinEntityInteractionRange(aabb, VANILLA_KEEP_BUFFER);
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(player).getInfDistance("keep_entity");
		if (v.infinite()) {
			return true;
		}
		if (Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS) {
			return player.isWithinEntityInteractionRange(aabb, v.value());
		}
		return player.isWithinEntityInteractionRange(aabb, VANILLA_KEEP_BUFFER);
	}

	/**
	 * Checks whether {@link net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal} should keep
	 * a Wandering Trader (or AbstractVillager) trading with {@code trader}.
	 * Preserves vanilla 4.0-block (16.0 sqr) cutoff when {@code keep_entity} is at vanilla default.
	 */
	public static boolean isWithinWanderingTraderDistance(AbstractVillager mob, Player trader) {
		if (!TargetPlayerManager.isEffectiveTarget(trader)) {
			return !(mob.distanceToSqr(trader) > 16.0);
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(trader).getInfDistance("keep_entity");
		if (v.infinite()) {
			return true;
		}
		if (Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS) {
			double maxRange = Math.max(0.0, trader.entityInteractionRange() + v.value());
			return !(mob.distanceToSqr(trader) > maxRange * maxRange);
		}
		return !(mob.distanceToSqr(trader) > 16.0);
	}

	/**
	 * Shared common check for {@link SignBlockEntity#playerIsTooFarAwayToEdit(UUID)},
	 * invoked by both server {@code SignBlockEntity.tick()} and client {@code AbstractSignEditScreen.isValid()}.
	 */
	public static @Nullable Boolean overrideSignTooFarAway(SignBlockEntity sign, UUID playerUuid) {
		Level level = sign.getLevel();
		if (level == null || !level.isLoaded(sign.getBlockPos())) {
			return null;
		}
		Player editingPlayer = level.getPlayerByUUID(playerUuid);
		if (editingPlayer == null || !TargetPlayerManager.isEffectiveTarget(editingPlayer)) {
			return null;
		}
		InfDistanceValue v = TargetPlayerManager.getEffectiveConfig(editingPlayer).getInfDistance("keep_sign");
		if (v.infinite()) {
			return Boolean.FALSE;
		}
		if (Math.abs(v.value() - VANILLA_KEEP_BUFFER) > EPS) {
			return !editingPlayer.isWithinBlockInteractionRange(sign.getBlockPos(), v.value());
		}
		return null;
	}

	// =========================================================================
	// [03] Hitbox Margin & 26.4 Spear AttackRange (Dual-Side Identical)
	// =========================================================================

	public static float getHitboxMarginExtra(@Nullable Entity entity) {
		if (!(entity instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 0.0F;
		}
		return Math.max(0.0F, TargetPlayerManager.getEffectiveConfig(player).getFloat("hitbox_margin"));
	}

	/**
	 * Adjusts an item's {@link AttackRange} component (e.g. 26.4 spears) identically on client and server.
	 * Crucial because {@code Action.STAB} ({@code PiercingWeapon.attack}) has zero +3.0 server buffer.
	 */
	public static @Nullable AttackRange adjustItemAttackRange(@Nullable Entity entity, @Nullable AttackRange raw) {
		if (raw == null || !(entity instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return raw;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getEffectiveConfig(player);
		float marginExtra = Math.max(0.0F, cfg.getFloat("hitbox_margin"));
		float spearMin = cfg.getFloat("spear_min_reach");
		float spearMax = cfg.getFloat("spear_max_reach");

		boolean minChanged = Math.abs(spearMin - VANILLA_SPEAR_MIN_REACH) > 1.0E-5F;
		boolean maxChanged = Math.abs(spearMax - VANILLA_SPEAR_MAX_REACH) > 1.0E-5F;
		boolean marginChanged = marginExtra > 1.0E-5F;

		if (!minChanged && !maxChanged && !marginChanged) {
			return raw;
		}

		float newMax = maxChanged ? spearMax : raw.maxReach();
		float newMaxCreative = maxChanged
			? Math.max(newMax, spearMax + Math.max(0.0F, raw.maxCreativeReach() - raw.maxReach()))
			: raw.maxCreativeReach();
		float newMin = minChanged ? spearMin : raw.minReach();
		float newMinCreative = minChanged ? spearMin : raw.minCreativeReach();

		// Guard against min > max when user lowers maxReach below minReach
		newMin = Math.min(newMin, newMax);
		newMinCreative = Math.min(newMinCreative, newMaxCreative);
		float newMargin = Math.max(0.0F, raw.hitboxMargin() + marginExtra);

		return new AttackRange(newMin, newMax, newMinCreative, newMaxCreative, newMargin, raw.mobFactor());
	}

	// =========================================================================
	// [07] Sweep, Mace Knockback, Projectile Margin
	// =========================================================================

	public static double getSweepRange(Player player) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_SWEEP_RANGE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("sweep_range");
	}

	public static double getMaceKnockbackRadius(@Nullable Entity attacker) {
		if (!(attacker instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_MACE_KNOCKBACK_RADIUS;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("mace_knockback_radius");
	}

	public static float computeProjectileMargin(Entity source, @Nullable Entity owner) {
		if (!(owner instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return Math.max(0.0F, Math.min(VANILLA_PROJECTILE_MARGIN, (source.tickCount - 2) / 20.0F));
		}
		float maxMargin = Math.max(0.0F, TargetPlayerManager.getEffectiveConfig(player).getFloat("projectile_margin"));
		if (Math.abs(maxMargin - VANILLA_PROJECTILE_MARGIN) <= 1.0E-5F) {
			return Math.max(0.0F, Math.min(VANILLA_PROJECTILE_MARGIN, (source.tickCount - 2) / 20.0F));
		}
		if (maxMargin <= 0.0F) {
			return 0.0F;
		}
		// Keep ticks 0-2 at 0.0 to avoid self-collision, then ramp to maxMargin by tick 8
		float ramp = (source.tickCount - 2) / 20.0F * (maxMargin / VANILLA_PROJECTILE_MARGIN);
		return Math.max(0.0F, Math.min(maxMargin, ramp));
	}

	// =========================================================================
	// [08]~[13] Pickup, XP Orb, Fishing, Sleep, Leash, Pet, Consumables & Items
	// =========================================================================

	public static double getPickupRange(Player player) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_PICKUP_RANGE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("pickup_range");
	}

	public static double getXpFollowRange(@Nullable Player player) {
		if (player == null || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_XP_FOLLOW_RANGE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("xp_follow_range");
	}

	public static boolean anyPlayerHasCustomXpFollowRange(Level level, @Nullable Player currentFollowing) {
		if (currentFollowing != null && Math.abs(getXpFollowRange(currentFollowing) - VANILLA_XP_FOLLOW_RANGE) > EPS) {
			return true;
		}
		for (Player p : level.players()) {
			if (Math.abs(getXpFollowRange(p) - VANILLA_XP_FOLLOW_RANGE) > EPS) {
				return true;
			}
		}
		return false;
	}

	public static double getFishingMaxDistSqr(@Nullable Player owner) {
		if (owner == null || !TargetPlayerManager.isEffectiveTarget(owner)) {
			return VANILLA_FISHING_MAX_DIST * VANILLA_FISHING_MAX_DIST;
		}
		double d = TargetPlayerManager.getEffectiveConfig(owner).getDouble("fishing_max_dist");
		return d * d;
	}

	public static double getBedReachRange(ServerPlayer player) {
		if (!TargetPlayerManager.isTarget(player)) {
			return VANILLA_BED_REACH;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("bed_reach_range");
	}

	public static double getBedMonsterRange(ServerPlayer player) {
		if (!TargetPlayerManager.isTarget(player)) {
			return VANILLA_BED_MONSTER_RANGE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("bed_monster_range");
	}

	public static double getEffectiveLeashSnapDistance(@Nullable Entity leashHolder, double vanillaSnap) {
		if (!(leashHolder instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return vanillaSnap;
		}
		double configured = TargetPlayerManager.getEffectiveConfig(player).getDouble("leash_snap_range");
		if (Math.abs(configured - VANILLA_LEASH_SNAP) <= EPS) {
			return vanillaSnap;
		}
		return vanillaSnap * (configured / VANILLA_LEASH_SNAP);
	}

	public static double getEffectiveLeashElasticDistance(@Nullable Entity leashHolder, double vanillaElastic) {
		if (!(leashHolder instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return vanillaElastic;
		}
		double configured = TargetPlayerManager.getEffectiveConfig(player).getDouble("leash_elastic_range");
		if (Math.abs(configured - VANILLA_LEASH_ELASTIC) <= EPS) {
			return vanillaElastic;
		}
		return vanillaElastic * (configured / VANILLA_LEASH_ELASTIC);
	}

	public static double getPetTeleportDistSqr(@Nullable LivingEntity owner) {
		if (!(owner instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_PET_TELEPORT * VANILLA_PET_TELEPORT;
		}
		double r = TargetPlayerManager.getEffectiveConfig(player).getDouble("pet_teleport_range");
		return r * r;
	}

	public static float getChorusTeleportDiameter(@Nullable LivingEntity user, float vanillaDiameter) {
		if (!(user instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return vanillaDiameter;
		}
		float configured = TargetPlayerManager.getEffectiveConfig(player).getFloat("chorus_teleport_diameter");
		if (Math.abs(configured - VANILLA_CHORUS_DIAMETER) <= 1.0E-5F) {
			return vanillaDiameter;
		}
		return vanillaDiameter * (configured / VANILLA_CHORUS_DIAMETER);
	}

	public static double getPotionRadiusMultiplier(@Nullable Entity owner) {
		if (!(owner instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 1.0;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("potion_splash_radius");
	}

	public static double getItemExplosionRadiusMultiplier(@Nullable Entity owner) {
		if (!(owner instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 1.0;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("item_explosion_radius_mult");
	}

	// =========================================================================
	// [15]~[19] Mob Visibility, Enderman, Creeper, Piglin, Animal Tempt
	// =========================================================================

	public static double getMobVisibilityMultiplier(@Nullable LivingEntity target) {
		if (!(target instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 1.0;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("mob_visibility_mult");
	}

	public static double getEndermanStareRange(@Nullable Player player) {
		if (player == null || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_ENDERMAN_STARE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("enderman_stare_range");
	}

	public static double getEndermanFreezeRange(@Nullable LivingEntity target) {
		if (!(target instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_ENDERMAN_FREEZE;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("enderman_freeze_range");
	}

	public static double getCreeperSwellRange(@Nullable LivingEntity target) {
		if (!(target instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_CREEPER_SWELL;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("creeper_swell_range");
	}

	public static double getCreeperAbortRange(@Nullable LivingEntity target) {
		if (!(target instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_CREEPER_ABORT;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("creeper_abort_range");
	}

	public static double getPiglinAngerRange(@Nullable Player player) {
		if (player == null || !TargetPlayerManager.isEffectiveTarget(player)) {
			return VANILLA_PIGLIN_ANGER;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("piglin_anger_range");
	}

	/**
	 * Returns Piglin walk-to-gold range for {@code item}.
	 * Strictly inspects {@code item.getOwner()} (no fallback to nearest player) so dispensers stay vanilla.
	 */
	public static double getPiglinGoldWalkRange(LivingEntity body, ItemEntity item, int vanillaRange) {
		if (!(body instanceof Piglin)) {
			return vanillaRange;
		}
		Entity owner = item.getOwner();
		if (!(owner instanceof Player player) || !TargetPlayerManager.isEffectiveTarget(player)) {
			return vanillaRange;
		}
		double configured = TargetPlayerManager.getEffectiveConfig(player).getDouble("piglin_gold_walk_range");
		if (Math.abs(configured - VANILLA_PIGLIN_GOLD_WALK) <= EPS) {
			return vanillaRange;
		}
		return configured;
	}

	public static double getAnimalTemptMultiplier(@Nullable Player player) {
		if (player == null || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 1.0;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("animal_tempt_mult");
	}

	public static boolean anyPlayerHasCustomAnimalTempt(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (Math.abs(getAnimalTemptMultiplier(player) - 1.0) > EPS) {
				return true;
			}
		}
		return false;
	}

	// =========================================================================
	// [18] & [20] Spawner, Trial Spawner, Vault, Beacon & Conduit
	// =========================================================================

	public static double getEffectiveSpawnerRange(Player player, int blockRequiredPlayerRange) {
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return blockRequiredPlayerRange;
		}
		double configured = TargetPlayerManager.getEffectiveConfig(player).getDouble("spawner_activation_range");
		if (Math.abs(configured - VANILLA_SPAWNER_RANGE) <= EPS) {
			return blockRequiredPlayerRange;
		}
		if (blockRequiredPlayerRange == (int) VANILLA_SPAWNER_RANGE) {
			return configured;
		}
		return blockRequiredPlayerRange * (configured / VANILLA_SPAWNER_RANGE);
	}

	public static boolean hasNearbyAlivePlayerForSpawner(Level level, BlockPos pos, int blockRequiredPlayerRange) {
		double cx = pos.getX() + 0.5;
		double cy = pos.getY() + 0.5;
		double cz = pos.getZ() + 0.5;
		for (Player player : level.players()) {
			if (EntitySelector.NO_SPECTATORS.test(player) && EntitySelector.LIVING_ENTITY_STILL_ALIVE.test(player)) {
				double range = getEffectiveSpawnerRange(player, blockRequiredPlayerRange);
				if (range > 0.0 && player.distanceToSqr(cx, cy, cz) < range * range) {
					return true;
				}
			}
		}
		return false;
	}

	public static boolean anyPlayerHasCustomSpawnerRange(Level level) {
		for (Player player : level.players()) {
			if (TargetPlayerManager.isEffectiveTarget(player)) {
				double configured = TargetPlayerManager.getEffectiveConfig(player).getDouble("spawner_activation_range");
				if (Math.abs(configured - VANILLA_SPAWNER_RANGE) > EPS) {
					return true;
				}
			}
		}
		return false;
	}

	public static List<UUID> detectTrialSpawnerPlayers(
		PlayerDetector detector,
		ServerLevel level,
		PlayerDetector.EntitySelector selector,
		BlockPos pos,
		double vanillaRange,
		boolean requireLineOfSight
	) {
		boolean excludeCreative = detector == PlayerDetector.NO_CREATIVE_PLAYERS;
		if (!excludeCreative && detector != PlayerDetector.INCLUDING_CREATIVE_PLAYERS) {
			return detector.detect(level, selector, pos, vanillaRange, requireLineOfSight);
		}
		boolean anyCustom = false;
		for (ServerPlayer sp : level.players()) {
			if (TargetPlayerManager.isTarget(sp)) {
				double cfgRange = TargetPlayerManager.getServerConfigOrVanilla(sp.getUUID()).getDouble("trial_spawner_range");
				if (Math.abs(cfgRange - VANILLA_TRIAL_SPAWNER_RANGE) > EPS) {
					anyCustom = true;
					break;
				}
			}
		}
		if (!anyCustom) {
			return detector.detect(level, selector, pos, vanillaRange, requireLineOfSight);
		}

		List<? extends Player> players = selector.getPlayers(level, p -> {
			if (p.isSpectator() || (excludeCreative && p.isCreative())) {
				return false;
			}
			double effRange = vanillaRange;
			if (TargetPlayerManager.isEffectiveTarget(p)) {
				double configured = TargetPlayerManager.getEffectiveConfig(p).getDouble("trial_spawner_range");
				if (Math.abs(configured - VANILLA_TRIAL_SPAWNER_RANGE) > EPS) {
					effRange = Math.abs(vanillaRange - VANILLA_TRIAL_SPAWNER_RANGE) <= EPS
						? configured
						: vanillaRange * (configured / VANILLA_TRIAL_SPAWNER_RANGE);
				}
			}
			return effRange > 0.0 && p.blockPosition().closerThan(pos, effRange);
		});

		List<UUID> out = new ArrayList<>(players.size());
		Vec3 center = Vec3.atCenterOf(pos);
		for (Player p : players) {
			if (!requireLineOfSight || hasDetectorLineOfSight(level, center, p.getEyePosition())) {
				out.add(p.getUUID());
			}
		}
		return out;
	}

	public static List<UUID> detectVaultPlayers(
		PlayerDetector detector,
		ServerLevel level,
		PlayerDetector.EntitySelector selector,
		BlockPos pos,
		double limit,
		double vanillaActivationRange,
		double vanillaDeactivationRange
	) {
		boolean excludeCreative = detector == PlayerDetector.NO_CREATIVE_PLAYERS;
		if (!excludeCreative && detector != PlayerDetector.INCLUDING_CREATIVE_PLAYERS) {
			return detector.detect(level, selector, pos, limit, false);
		}
		boolean anyCustom = false;
		for (ServerPlayer sp : level.players()) {
			if (TargetPlayerManager.isTarget(sp)) {
				double cfgRange = TargetPlayerManager.getServerConfigOrVanilla(sp.getUUID()).getDouble("vault_activation_range");
				if (Math.abs(cfgRange - VANILLA_VAULT_RANGE) > EPS) {
					anyCustom = true;
					break;
				}
			}
		}
		if (!anyCustom) {
			return detector.detect(level, selector, pos, limit, false);
		}

		boolean isDeactivation = Math.abs(limit - vanillaDeactivationRange) <= EPS
			&& Math.abs(vanillaDeactivationRange - vanillaActivationRange) > EPS;
		double hysteresis = Math.max(0.5, vanillaDeactivationRange - vanillaActivationRange);

		List<? extends Player> players = selector.getPlayers(level, p -> {
			if (p.isSpectator() || (excludeCreative && p.isCreative())) {
				return false;
			}
			double effRange = limit;
			if (TargetPlayerManager.isEffectiveTarget(p)) {
				double configured = TargetPlayerManager.getEffectiveConfig(p).getDouble("vault_activation_range");
				if (Math.abs(configured - VANILLA_VAULT_RANGE) > EPS) {
					effRange = isDeactivation ? (configured + hysteresis) : configured;
				}
			}
			return effRange > 0.0 && p.blockPosition().closerThan(pos, effRange);
		});

		List<UUID> out = new ArrayList<>(players.size());
		for (Player p : players) {
			out.add(p.getUUID());
		}
		return out;
	}

	private static boolean hasDetectorLineOfSight(Level level, Vec3 origin, Vec3 dest) {
		BlockHitResult hitResult = level.clip(
			new ClipContext(dest, origin, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty())
		);
		return hitResult.getBlockPos().equals(BlockPos.containing(origin)) || hitResult.getType() == HitResult.Type.MISS;
	}

	public static double getBeaconConduitMultiplier(@Nullable Player player) {
		if (player == null || !TargetPlayerManager.isEffectiveTarget(player)) {
			return 1.0;
		}
		return TargetPlayerManager.getEffectiveConfig(player).getDouble("beacon_conduit_range_mult");
	}

	public static double getMaxBeaconConduitMultiplier(ServerLevel level) {
		double max = 1.0;
		for (ServerPlayer player : level.players()) {
			double m = getBeaconConduitMultiplier(player);
			if (m > max) {
				max = m;
			}
		}
		return max;
	}

	public static boolean anyPlayerHasCustomBeaconConduitMultiplier(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (Math.abs(getBeaconConduitMultiplier(player) - 1.0) > EPS) {
				return true;
			}
		}
		return false;
	}
}
