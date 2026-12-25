package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrialSpawnerStateData.class)
public abstract class TrialSpawnerStateDataReachMixin {
	@WrapOperation(
		method = "tryDetectPlayers",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector;detect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector$EntitySelector;Lnet/minecraft/core/BlockPos;DZ)Ljava/util/List;"
		)
	)
	private List<UUID> dreamsmod$customTrialSpawnerDetect(
		PlayerDetector detector,
		ServerLevel level,
		PlayerDetector.EntitySelector selector,
		BlockPos spawnerPos,
		double requiredPlayerRange,
		boolean requireLineOfSight,
		Operation<List<UUID>> original
	) {
		return ReachLogic.detectTrialSpawnerPlayers(detector, level, selector, spawnerPos, requiredPlayerRange, requireLineOfSight);
	}
}
