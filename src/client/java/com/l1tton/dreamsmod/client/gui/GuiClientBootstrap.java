package com.l1tton.dreamsmod.client.gui;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.client.hotkey.DreamShortcutActions;
import com.l1tton.dreamsmod.client.gui.screen.DreamsBaseScreen;
import com.l1tton.dreamsmod.client.gui.screen.DreamsHubScreen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Registers all DreamsMod key mappings in the vanilla controls category
 * (MC 26.4 SDL3 InputConstants + Fabric KeyMappingHelper) and dispatches their
 * actions on client ticks. All bindings are also editable from the panel settings screen.
 */
public final class GuiClientBootstrap {
	public static final KeyMapping.Category DREAMSMOD_CATEGORY =
		KeyMapping.Category.register(Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "main"));

	public static KeyMapping openPanelKey;
	public static KeyMapping toggleElytraKey;
	public static KeyMapping toggleAimAssistKey;
	public static KeyMapping toggleAutoJumpKey;
	public static KeyMapping toggleModEnabledKey;

	private GuiClientBootstrap() {
	}

	public static void initClient() {
		// F12 and F7-F10 are all free in vanilla 26.4 (G is "Quick Actions" in 26.4),
		// and every binding remains fully rebindable in both settings UIs.
		openPanelKey = registerKeyboard("key.dreamsmod.open_panel", InputConstants.KEY_F12);
		toggleElytraKey = registerKeyboard("key.dreamsmod.toggle_elytra", InputConstants.KEY_F7);
		toggleAimAssistKey = registerKeyboard("key.dreamsmod.toggle_aim_assist", InputConstants.KEY_F8);
		toggleAutoJumpKey = registerKeyboard("key.dreamsmod.toggle_auto_jump", InputConstants.KEY_F9);
		toggleModEnabledKey = registerKeyboard("key.dreamsmod.toggle_mod_enabled", InputConstants.KEY_F10);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openPanelKey != null && openPanelKey.consumeClick()) {
				if (client.level == null || client.player == null) {
					continue;
				}
				if (!DreamShortcutActions.requireServerModReady(client)) {
					continue;
				}
				if (client.gui.screen() == null) {
					client.gui.setScreen(new DreamsHubScreen());
				} else if (client.gui.screen() instanceof DreamsBaseScreen baseScreen && !baseScreen.isCapturingKey()) {
					client.gui.setScreen(null);
				}
			}

			// Parameter / master switches are gameplay-only so typing in search boxes or
			// capturing a new key binding cannot accidentally toggle a feature.
			handleGameplayKey(client, toggleElytraKey, DreamShortcutActions::toggleAerodynamicElytra);
			handleGameplayKey(client, toggleAimAssistKey, DreamShortcutActions::toggleAimAssist);
			handleGameplayKey(client, toggleAutoJumpKey, DreamShortcutActions::toggleAutoJump);
			handleGameplayKey(client, toggleModEnabledKey, DreamShortcutActions::toggleModEnabled);
		});
	}

	private static KeyMapping registerKeyboard(String translationKey, int defaultKeyCode) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(
			translationKey, InputConstants.Type.KEYBOARD, defaultKeyCode, DREAMSMOD_CATEGORY
		));
	}

	private static void handleGameplayKey(Minecraft client, @Nullable KeyMapping mapping, Consumer<Minecraft> action) {
		while (mapping != null && mapping.consumeClick()) {
			if (client.player != null && client.level != null && client.gui.screen() == null) {
				action.accept(client);
			}
		}
	}

	/** All DreamsMod bindings in stable display order; used by the in-panel key settings screen. */
	public static List<KeyMapping> keyMappings() {
		return List.of(openPanelKey, toggleElytraKey, toggleAimAssistKey, toggleAutoJumpKey, toggleModEnabledKey);
	}
}
