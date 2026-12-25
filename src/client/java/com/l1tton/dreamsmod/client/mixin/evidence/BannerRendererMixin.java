package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.1 (Feature 3): Salts banner waving phase to hide (7x + 9y + 13z) coordinate hash.
 */
@Mixin(BannerRenderer.class)
public abstract class BannerRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BannerBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/BannerRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
		at = @At("TAIL")
	)
	private void dreamsmod$saltBannerPhase(
		BannerBlockEntity blockEntity,
		BannerRenderState state,
		float partialTicks,
		Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress,
		CallbackInfo ci
	) {
		if (!CoordShieldState.isActive()) {
			return;
		}
		long gameTime = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() : 0L;
		long mixed = HashCommon.mix(blockEntity.getBlockPos().asLong() ^ CoordShieldState.sessionSalt());
		state.phase = ((float) Math.floorMod(mixed + gameTime, 100L) + partialTicks) / 100.0F;
	}
}
