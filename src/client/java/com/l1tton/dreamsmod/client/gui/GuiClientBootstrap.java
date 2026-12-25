package com.l1tton.dreamsmod.client.gui;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.client.gui.screen.DreamsBaseScreen;
import com.l1tton.dreamsmod.client.gui.screen.DreamsHubScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Registers the DreamsMod GUI key mapping (MC 26.4 SDL3 InputConstants + Fabric KeyMappingHelper)
 * and listens on client ticks to open/close the translucent Litematica-style Hub panel.
 */
public final class GuiClientBootstrap {
	public static final KeyMapping.Category DREAMSMOD_CATEGORY =
		KeyMapping.Category.register(Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "main"));

	public static KeyMapping openPanelKey;

	private GuiClientBootstrap() {
	}

	public static void initClient() {
		// Default key: G (SDL scancode 10), avoids conflicts with Litematica (M) and minimap mods; freely rebindable.
		openPanelKey = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.dreamsmod.open_panel", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, DREAMSMOD_CATEGORY)
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openPanelKey != null && openPanelKey.consumeClick()) {
				if (client.level == null || client.player == null) {
					continue;
				}
				if (client.gui.screen() == null) {
					client.gui.setScreen(new DreamsHubScreen());
				} else if (client.gui.screen() instanceof DreamsBaseScreen) {
					client.gui.screen().onClose();
				}
			}
		});
	}
}
