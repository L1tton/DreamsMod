package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import net.minecraft.client.renderer.WorldBorderRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Evidence 2.1 (Feature 6): Salts both vertical cameraY phase (v0/v1 in prepare)
 * and horizontal border parity UV (u0x/u0z baked in rebuildWorldBorderBuffer).
 */
@Mixin(WorldBorderRenderer.class)
public abstract class WorldBorderRendererMixin {
	@ModifyArgs(
		method = "prepare",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/WorldBorderRenderer;rebuildWorldBorderBuffer(Lnet/minecraft/client/renderer/state/level/WorldBorderRenderState;DDDFFF)V"
		)
	)
	private void dreamsmod$saltWorldBorderVPhase(Args args) {
		if (!CoordShieldState.isActive()) {
			return;
		}
		float vPhase = ((CoordShieldState.sessionSalt() >>> 16) & 0xFFFFL) / 65536.0F;
		float v1 = args.get(5);
		float v0 = args.get(6);
		args.set(5, v1 + vPhase);
		args.set(6, v0 + vPhase);
	}

	@ModifyArg(
		method = "rebuildWorldBorderBuffer",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setUv(FF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
		),
		index = 0
	)
	private float dreamsmod$saltWorldBorderUPhase(float u) {
		if (!CoordShieldState.isActive()) {
			return u;
		}
		float uPhase = (CoordShieldState.sessionSalt() & 0xFFFFL) / 65536.0F;
		return u + uPhase;
	}
}
