package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Evidence 2.1 (Features 1 & 2):
 * - Zeroes block OffsetType offsets (skipping collision-bearing bamboo/pointed_dripstone/sulfur_spike in LAN/multiplayer)
 * - Mixes BlockStateBase.getSeed(BlockPos) at RETURN with a per-session 64-bit salt (preserves multi-block halves)
 * Common-safe: reads only volatile state in CoordShieldState, never touches Minecraft.getInstance().
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseEvidenceMixin {
	@Shadow
	protected abstract BlockState asState();

	@Inject(method = "getOffset", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$suppressBlockOffset(BlockPos pos, CallbackInfoReturnable<Vec3> cir) {
		if (CoordShieldState.shouldSuppressOffset(this.asState())) {
			cir.setReturnValue(Vec3.ZERO);
		}
	}

	@Inject(method = "getSeed", at = @At("RETURN"), cancellable = true)
	private void dreamsmod$obfuscateBlockSeed(BlockPos pos, CallbackInfoReturnable<Long> cir) {
		if (CoordShieldState.isActiveForClientRender()) {
			cir.setReturnValue(CoordShieldState.mixBlockSeed(cir.getReturnValueJ()));
		}
	}
}
