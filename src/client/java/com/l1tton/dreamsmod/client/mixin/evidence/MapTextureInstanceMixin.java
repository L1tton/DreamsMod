package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.1 (Feature 9): Pure client-side GPU texture upload obfuscation for Nether / ceiling-dimension
 * static gray-brown coordinate noise maps (non-zero pixels strictly MapColor.DIRT / MapColor.STONE).
 * Preserves brightness shade (low 2 bits), never mutates server map_*.dat, and cleanly reverts via resetData().
 */
@Mixin(targets = "net.minecraft.client.resources.MapTextureManager$MapInstance")
public abstract class MapTextureInstanceMixin {
	@Shadow
	private MapItemSavedData data;

	@Shadow
	private boolean requiresUpload;

	@Shadow
	@Final
	private TextureResources textureResources;

	@Inject(method = "updateTextureIfNeeded", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$obfuscateCeilingMapTexture(CallbackInfo ci) {
		if (!this.requiresUpload || !CoordShieldState.isActive()) {
			return;
		}
		byte[] colors = this.data.colors;
		if (!isCeilingNoiseMap(colors)) {
			return;
		}

		long salt = CoordShieldState.sessionSalt();
		try (NativeImage pixels = new NativeImage(128, 128, false)) {
			for (int y = 0; y < 128; y++) {
				for (int x = 0; x < 128; x++) {
					int i = x + y * 128;
					int val = colors[i] & 0xFF;
					if (val == 0) {
						pixels.setPixel(x, y, 0);
					} else {
						int brightnessBits = val & 3;
						long h = HashCommon.mix((((long) x << 16) | (y & 0xFFFFL)) ^ salt);
						int newColorId = ((h & 1L) == 0L) ? MapColor.DIRT.id : MapColor.STONE.id;
						int packed = (newColorId << 2) | brightnessBits;
						pixels.setPixel(x, y, MapColor.getColorFromPackedId(packed));
					}
				}
			}
			pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.textureResources.texture());
		}

		this.requiresUpload = false;
		ci.cancel();
	}

	private static boolean isCeilingNoiseMap(byte[] colors) {
		boolean hasDirt = false;
		boolean hasStone = false;
		for (byte b : colors) {
			int val = b & 0xFF;
			if (val == 0) {
				continue;
			}
			int colorId = val >> 2;
			if (colorId == MapColor.DIRT.id) {
				hasDirt = true;
			} else if (colorId == MapColor.STONE.id) {
				hasStone = true;
			} else {
				return false;
			}
		}
		return hasDirt && hasStone;
	}
}
