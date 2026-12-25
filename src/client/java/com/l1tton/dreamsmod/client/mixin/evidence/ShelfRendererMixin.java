package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CoordShieldState;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.blockentity.ShelfRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Evidence 2.1 (Feature 5): Salts shelf item render seed passed to ItemModelResolver,
 * breaking coordinate deduction from targetless compass / recovery compass wobble phases on shelves
 * without breaking valid same-dimension compasses.
 */
@Mixin(ShelfRenderer.class)
public abstract class ShelfRendererMixin {
	@ModifyArg(
		method = "extractRenderState(Lnet/minecraft/world/level/block/entity/ShelfBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/ShelfRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForTopItem(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/ItemOwner;I)V"
		),
		index = 5
	)
	private int dreamsmod$saltShelfItemSeed(int vanillaSeed) {
		if (!CoordShieldState.isActive()) {
			return vanillaSeed;
		}
		long salt = CoordShieldState.sessionSalt();
		int saltInt = (int) (salt ^ (salt >>> 32));
		return HashCommon.mix(vanillaSeed ^ saltInt);
	}
}
