package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientController;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Evidence 2.4 (Disabled mode): Forces {@code glintAlpha = 0.0} in {@code GlobalSettingsUniform.update}
 * so enchantment glint truly disappears transparently instead of freezing as a static purple sheet.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@ModifyArg(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/GlobalSettingsUniform;update(IIDJFILnet/minecraft/world/phys/Vec3;Z)V"
		),
		index = 2
	)
	private double dreamsmod$suppressGlintStrength(double glintStrength) {
		return EvidenceClientController.isGlintDisabled() ? 0.0 : glintStrength;
	}
}
