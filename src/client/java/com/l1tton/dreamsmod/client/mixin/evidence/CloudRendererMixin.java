package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientController;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Evidence 2.3: Decouples cloud movement clock in MC 26.4 {@code CloudRenderer.prepare}:
 * - Disabled: freezes gameTime=0, partialTicks=0
 * - Normal / Backward: adds virtualCloudTickOffset (jumped on timer in Backward mode, or on 2.5.5 close anomaly)
 */
@Mixin(CloudRenderer.class)
public abstract class CloudRendererMixin {
	@ModifyVariable(
		method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 0
	)
	private long dreamsmod$overrideCloudGameTime(long gameTime) {
		if (EvidenceClientController.isCloudDisabled()) {
			return 0L;
		}
		long offset = EvidenceClientController.getVirtualCloudTickOffset();
		return offset != 0L ? gameTime + offset : gameTime;
	}

	@ModifyVariable(
		method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 1
	)
	private float dreamsmod$overrideCloudPartialTicks(float partialTicks) {
		if (EvidenceClientController.isCloudDisabled()) {
			return 0.0F;
		}
		return partialTicks;
	}
}
