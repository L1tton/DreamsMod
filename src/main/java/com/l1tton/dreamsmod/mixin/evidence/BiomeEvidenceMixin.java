package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Evidence 2.1 (Feature 7): Translates swamp dual-tone grass noise (fixed seed 2345L)
 * sampling coordinates by a session-salted offset when coordinate shielding is active.
 * Common-safe: reads only volatile state in CoordShieldState.
 */
@Mixin(Biome.class)
public abstract class BiomeEvidenceMixin {
	@Shadow
	@Final
	private BiomeSpecialEffects specialEffects;

	@ModifyVariable(method = "getGrassColor", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double dreamsmod$shiftSwampGrassX(double x) {
		if (CoordShieldState.isActiveForClientRender()
			&& this.specialEffects.grassColorModifier() == BiomeSpecialEffects.GrassColorModifier.SWAMP) {
			return x + CoordShieldState.swampOffsetX();
		}
		return x;
	}

	@ModifyVariable(method = "getGrassColor", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double dreamsmod$shiftSwampGrassZ(double z) {
		if (CoordShieldState.isActiveForClientRender()
			&& this.specialEffects.grassColorModifier() == BiomeSpecialEffects.GrassColorModifier.SWAMP) {
			return z + CoordShieldState.swampOffsetZ();
		}
		return z;
	}
}
