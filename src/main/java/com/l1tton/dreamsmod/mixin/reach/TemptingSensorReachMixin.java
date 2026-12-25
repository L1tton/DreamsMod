package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TemptingSensor.class)
public abstract class TemptingSensorReachMixin {
	@Shadow
	@Final
	private static TargetingConditions TEMPT_TARGETING;

	@Shadow
	private boolean playerHoldingTemptation(PathfinderMob mob, Player player) {
		throw new AssertionError();
	}

	@Inject(
		method = "doTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void dreamsmod$customPerPlayerTemptSensor(ServerLevel level, PathfinderMob body, CallbackInfo ci) {
		if (!ReachLogic.anyPlayerHasCustomAnimalTempt(level)) {
			return;
		}
		ci.cancel();

		Brain<?> brain = body.getBrain();
		double baseRange = body.getAttributeValue(Attributes.TEMPT_RANGE);
		List<Player> players = level.players()
			.stream()
			.filter(EntitySelector.NO_SPECTATORS)
			.filter(player -> {
				double effRange = baseRange * ReachLogic.getAnimalTemptMultiplier(player);
				if (effRange <= 0.0) {
					return false;
				}
				return TEMPT_TARGETING.copy().range(effRange).test(level, body, player);
			})
			.filter(p -> this.playerHoldingTemptation(body, p))
			.filter(player -> !body.hasPassenger(player))
			.sorted(Comparator.comparingDouble(body::distanceToSqr))
			.map(p -> (Player) p)
			.toList();

		if (!players.isEmpty()) {
			brain.setMemory(MemoryModuleType.TEMPTING_PLAYER, players.get(0));
		} else {
			brain.eraseMemory(MemoryModuleType.TEMPTING_PLAYER);
		}
	}
}
