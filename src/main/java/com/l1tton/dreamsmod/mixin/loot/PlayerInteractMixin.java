package com.l1tton.dreamsmod.mixin.loot;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.l1tton.dreamsmod.feature.loot.LootContextPlayerResolver;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Captures the server-side interacting {@link ServerPlayer} UUID on the main thread
 * during {@link Player#interactOn(Entity, InteractionHand, Vec3)} as a leak-proof fallback
 * for {@code LootContextParamSets.SHEARING} (where MC only passes the sheared mob as THIS_ENTITY).
 * Dispenser shearing bypasses {@code interactOn}, keeping ThreadLocal null -> 100% vanilla.
 */
@Mixin(Player.class)
public abstract class PlayerInteractMixin {
	@WrapMethod(method = "interactOn")
	private InteractionResult dreamsmod$captureInteractingPlayer(
		Entity entity,
		InteractionHand hand,
		Vec3 location,
		Operation<InteractionResult> original
	) {
		if (!((Object) this instanceof ServerPlayer sp)) {
			return original.call(entity, hand, location);
		}
		UUID previous = LootContextPlayerResolver.pushInteractingPlayer(sp.getUUID());
		try {
			return original.call(entity, hand, location);
		} finally {
			LootContextPlayerResolver.popInteractingPlayer(previous);
		}
	}
}
