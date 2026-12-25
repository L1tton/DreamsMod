package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Evidence 2.1 (Feature 4): Salts both weather column coordinate formulas in WeatherEffectRenderer:
 * - Formula 1 (extractRenderState L87): XOR column seed passed to RandomSource.setSeed
 * - Formula 2 (createRainColumnInstance L166): additive low-8-bit tickOffset
 */
@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {
	@ModifyArg(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;setSeed(J)V"),
		index = 0
	)
	private long dreamsmod$saltWeatherColumnSeed(long vanillaSeed) {
		if (CoordShieldState.isActive()) {
			return HashCommon.mix(vanillaSeed ^ CoordShieldState.sessionSalt());
		}
		return vanillaSeed;
	}

	@Inject(method = "createRainColumnInstance", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$saltRainTickOffset(
		RandomSource random,
		long ticks,
		int x,
		int bottomY,
		int topY,
		int z,
		int lightCoords,
		float partialTicks,
		CallbackInfoReturnable<WeatherEffectRenderer.ColumnInstance> cir
	) {
		if (!CoordShieldState.isActive()) {
			return;
		}
		int wrappedTicks = (int) (ticks & 131071L);
		long salted = HashCommon.mix((((long) x << 32) ^ (z & 0xFFFFFFFFL)) ^ CoordShieldState.sessionSalt());
		int tickOffset = (int) (salted & 0xFFL);
		float blockPosRainSpeed = 3.0F + random.nextFloat();
		float textureOffset = -(wrappedTicks + tickOffset + partialTicks) / 32.0F * blockPosRainSpeed;
		float wrappedTextureOffset = textureOffset % 32.0F;
		cir.setReturnValue(new WeatherEffectRenderer.ColumnInstance(x, z, bottomY, topY, 0.0F, wrappedTextureOffset, lightCoords));
	}
}
