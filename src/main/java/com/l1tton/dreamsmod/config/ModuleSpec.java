package com.l1tton.dreamsmod.config;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public record ModuleSpec(
	String id,
	Pillar pillar,
	String title,
	String iconKey,
	@Nullable Identifier iconItemId
) {
	public boolean isLootModule() {
		return "loot".equals(this.id);
	}
}
