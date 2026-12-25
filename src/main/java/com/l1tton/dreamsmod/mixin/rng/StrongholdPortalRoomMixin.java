package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [25] Stronghold End Portal Frame pre-filled Eye of Ender probability (vanilla 10% per frame).
 * Uses lock-free async player snapshot ({@code TargetPlayerManager.findNearestTargetConfigAsync})
 * to remain 100% thread-safe on background chunk-generation worker threads.
 */
@Mixin(StrongholdPieces.PortalRoom.class)
public abstract class StrongholdPortalRoomMixin {
	@WrapOperation(
		method = "postProcess",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextFloat()F"
		)
	)
	private float dreamsmod$modifyPortalEyeRoll(
		RandomSource random,
		Operation<Float> original,
		WorldGenLevel level,
		StructureManager structureManager,
		ChunkGenerator generator,
		RandomSource randomArg,
		BoundingBox chunkBB,
		ChunkPos chunkPos,
		BlockPos referencePos
	) {
		double cx = (chunkBB.minX() + chunkBB.maxX()) * 0.5;
		double cy = (chunkBB.minY() + chunkBB.maxY()) * 0.5;
		double cz = (chunkBB.minZ() + chunkBB.maxZ()) * 0.5;
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfigAsync(
			level.getLevel().dimension(), cx, cy, cz, 640.0
		);
		if (cfg == null) {
			return original.call(random);
		}
		double eyePercent = cfg.getDouble(RngConfigHelper.OPT_PORTAL_EYE);
		if (RngConfigHelper.isDefaultPercent(eyePercent, 10.0)) {
			return original.call(random);
		}
		double prob = RngConfigHelper.clampProb(eyePercent / 100.0);
		// Compared via (> 0.9F); 1.0F always fills eye, 0.0F never fills eye.
		return random.nextDouble() < prob ? 1.0F : 0.0F;
	}
}
