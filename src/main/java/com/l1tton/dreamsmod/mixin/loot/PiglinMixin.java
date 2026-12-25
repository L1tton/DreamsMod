package com.l1tton.dreamsmod.mixin.loot;

import com.l1tton.dreamsmod.feature.loot.PiglinBarterTracker;
import java.util.UUID;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Piglin.class)
public abstract class PiglinMixin implements PiglinBarterTracker {
	@Unique
	private @Nullable UUID dreamsmod$bartererUuid;

	@Override
	public @Nullable UUID dreamsmod$getBartererUuid() {
		return this.dreamsmod$bartererUuid;
	}

	@Override
	public void dreamsmod$setBartererUuid(@Nullable UUID uuid) {
		this.dreamsmod$bartererUuid = uuid;
	}
}
