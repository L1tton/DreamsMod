package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientController;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Evidence 2.4: Adds virtualGlintMillisOffset AFTER vanilla {@code glintSpeed * 8.0} multiplication
 * in {@code TextureTransform.setupGlintTexturing}, ensuring consistent 7,000..45,000 ms phase jumps
 * even when vanilla glintSpeed is scaled or zero.
 */
@Mixin(TextureTransform.class)
public abstract class TextureTransformMixin {
	@ModifyVariable(method = "setupGlintTexturing", at = @At("STORE"), ordinal = 0)
	private static long dreamsmod$offsetGlintMillis(long millis) {
		long offset = EvidenceClientController.getVirtualGlintMillisOffset();
		return offset != 0L ? millis + offset : millis;
	}
}
