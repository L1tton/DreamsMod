package com.l1tton.dreamsmod.feature.loot;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * Resolves the triggering {@link ServerPlayer} UUID from any MC 26.4 {@link LootContext}
 * across all {@code LootContextParamSets}, strictly returning {@code null} for natural,
 * hopper/dispenser, mob-vs-mob, vault preview, and trial-spawner triggers so they remain vanilla.
 */
public final class LootContextPlayerResolver {
	private static final ThreadLocal<@Nullable UUID> CURRENT_INTERACTING_PLAYER = new ThreadLocal<>();

	private LootContextPlayerResolver() {
	}

	public static @Nullable UUID pushInteractingPlayer(@Nullable UUID playerUuid) {
		UUID previous = CURRENT_INTERACTING_PLAYER.get();
		CURRENT_INTERACTING_PLAYER.set(playerUuid);
		return previous;
	}

	public static void popInteractingPlayer(@Nullable UUID previous) {
		if (previous == null) {
			CURRENT_INTERACTING_PLAYER.remove();
		} else {
			CURRENT_INTERACTING_PLAYER.set(previous);
		}
	}

	/**
	 * Resolves the single player UUID responsible for triggering this loot roll,
	 * or {@code null} if triggered by environment / dispenser / hopper / non-player mob.
	 */
	public static @Nullable UUID resolvePlayerUuid(LootContext context) {
		if (context == null) {
			return null;
		}

		// 1. ENTITY death loot (has DAMAGE_SOURCE):
		// CRITICAL: THIS_ENTITY here is the KILLED victim (which could be a ServerPlayer!).
		// Never fall through to THIS_ENTITY; only inspect ATTACKING_ENTITY -> LAST_DAMAGE_PLAYER.
		if (context.hasParameter(LootContextParams.DAMAGE_SOURCE)) {
			Entity attacker = context.getOptional(LootContextParams.ATTACKING_ENTITY);
			if (attacker instanceof ServerPlayer sp) {
				return sp.getUUID();
			}
			Player lastDamagePlayer = context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER);
			if (lastDamagePlayer instanceof ServerPlayer sp) {
				return sp.getUUID();
			}
			return null;
		}

		// 2. ENTITY_INTERACT / BLOCK_INTERACT (armadillo brush, beehive, sweet berries, cave vines, pumpkin carve, etc.)
		Entity interacting = context.getOptional(LootContextParams.INTERACTING_ENTITY);
		if (interacting instanceof ServerPlayer sp) {
			return sp.getUUID();
		}

		// 3. THIS_ENTITY-based contexts:
		// CHEST, BLOCK, ARCHAEOLOGY, VAULT (unlock), ADVANCEMENT_*, BLOCK_USE, FISHING, PIGLIN_BARTER, GIFT, SHEARING
		Entity thisEntity = context.getOptional(LootContextParams.THIS_ENTITY);
		if (thisEntity instanceof ServerPlayer sp) {
			return sp.getUUID();
		}

		// FISHING: THIS_ENTITY is the FishingHook bobber, not the player
		if (thisEntity instanceof FishingHook hook) {
			Player owner = hook.getPlayerOwner();
			return owner instanceof ServerPlayer sp ? sp.getUUID() : null;
		}

		// PIGLIN_BARTER: THIS_ENTITY is the Piglin; read exact tracked barterer UUID
		if (thisEntity instanceof Piglin piglin) {
			return ((PiglinBarterTracker) piglin).dreamsmod$getBartererUuid();
		}

		// GIFT (Cat morning gift): THIS_ENTITY is the tamed Cat
		if (thisEntity instanceof Cat cat) {
			EntityReference<LivingEntity> ownerRef = cat.getOwnerReference();
			return ownerRef != null ? ownerRef.getUUID() : null;
		}

		// GIFT (Villager Hero of the Village): THIS_ENTITY is the Villager
		if (thisEntity instanceof Villager villager) {
			Optional<LivingEntity> target = villager.getBrain().getMemory(MemoryModuleType.INTERACTION_TARGET);
			if (target.isPresent() && target.get() instanceof ServerPlayer sp) {
				return sp.getUUID();
			}
			return null;
		}

		// SHEARING fallback: THIS_ENTITY is the sheared mob (Sheep, Mooshroom, SnowGolem, Bogged, etc.).
		// Dispenser shearing does not pass through Player.interactOn, so ThreadLocal is null -> vanilla.
		if (thisEntity != null && context.hasParameter(LootContextParams.TOOL)) {
			return CURRENT_INTERACTING_PLAYER.get();
		}

		return null;
	}
}
