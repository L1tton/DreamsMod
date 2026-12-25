package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import net.minecraft.world.level.block.entity.vault.VaultSharedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VaultSharedData.class)
public abstract class VaultSharedDataReachMixin {
	@WrapOperation(
		method = "updateConnectedPlayersWithinRange",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector;detect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/trialspawner/PlayerDetector$EntitySelector;Lnet/minecraft/core/BlockPos;DZ)Ljava/util/List;"
		)
	)
	private List<UUID> dreamsmod$customVaultDetect(
		PlayerDetector detector,
		ServerLevel serverLevel,
		PlayerDetector.EntitySelector selector,
		BlockPos pos,
		double limit,
		boolean requireLineOfSight,
		Operation<List<UUID>> original,
		ServerLevel outerLevel,
		BlockPos outerPos,
		VaultServerData serverData,
		VaultConfig config,
		double outerLimit
	) {
		return ReachLogic.detectVaultPlayers(
			detector, serverLevel, selector, pos, limit, config.activationRange(), config.deactivationRange()
		);
	}
}
