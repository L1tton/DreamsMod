package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Evidence 2.1 (Feature 8): Applies a deterministic per-session +-2 block XZ perturbation
 * to biome tint lookups in {@code ClientLevel.calculateBlockTint} (only if the perturbed chunk is loaded),
 * obscuring 4x4x4 Voronoi biomeZoomSeed boundary staircases without affecting biome interiors.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelTintMixin {
	@WrapOperation(
		method = "calculateBlockTint",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"
		)
	)
	private Holder<Biome> dreamsmod$perturbBiomeTintLookup(
		ClientLevel instance,
		BlockPos samplePos,
		Operation<Holder<Biome>> original
	) {
		if (CoordShieldState.isActive()) {
			long h = HashCommon.mix(samplePos.asLong() ^ CoordShieldState.sessionSalt());
			int dx = (int) Math.floorMod(h, 5L) - 2;
			int dz = (int) Math.floorMod(h >>> 8, 5L) - 2;
			if (dx != 0 || dz != 0) {
				int px = samplePos.getX() + dx;
				int pz = samplePos.getZ() + dz;
				if (instance.hasChunk(SectionPos.blockToSectionCoord(px), SectionPos.blockToSectionCoord(pz))) {
					return original.call(instance, new BlockPos(px, samplePos.getY(), pz));
				}
			}
		}
		return original.call(instance, samplePos);
	}
}
