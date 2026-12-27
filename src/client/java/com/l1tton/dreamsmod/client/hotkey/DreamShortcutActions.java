package com.l1tton.dreamsmod.client.hotkey;

import com.l1tton.dreamsmod.client.network.DreamsModClientNetworking;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.config.OptionSpec;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Actions invoked by DreamsMod's rebindable in-game shortcuts.
 *
 * <p>The three targeted shortcuts modify their own option and immediately save/sync.
 * The master shortcut only flips {@link PlayerDreamsConfig#isEnabled()} and therefore
 * never changes any option, loot override, preset match state, or modified counter.
 */
public final class DreamShortcutActions {
	private static final String OPT_ELYTRA_DRAG = "elytra_drag";

	private DreamShortcutActions() {
	}

	public static void toggleAerodynamicElytra(Minecraft client) {
		if (!requireEditable(client)) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		OptionSpec spec = OptionRegistry.getOption(OPT_ELYTRA_DRAG);
		if (spec == null) {
			return;
		}
		boolean switchingToDream = !spec.valuesEqual(cfg.getValue(spec.id()), spec.dreamValue());
		Object next = switchingToDream ? spec.dreamValue() : spec.vanillaDefault();
		cfg.setValue(spec.id(), next);
		ClientConfigBridge.saveAndSyncToServer();

		String value = spec.formatNumber(((Number) next).doubleValue());
		sendToggleReminder(client,
			switchingToDream ? "新型空气动力学鞘翅：Dream 参数 " + value : "新型空气动力学鞘翅：无参数 " + value,
			switchingToDream ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	public static void toggleAimAssist(Minecraft client) {
		if (!requireEditable(client)) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean enabled = !cfg.getBool("aim_on");
		cfg.setBool("aim_on", enabled);
		ClientConfigBridge.saveAndSyncToServer();
		sendToggleReminder(client, enabled ? "瞄准辅助：开启" : "瞄准辅助：关闭",
			enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	public static void toggleAutoJump(Minecraft client) {
		if (!requireEditable(client)) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean enabled = !cfg.getBool("edge_jump");
		cfg.setBool("edge_jump", enabled);
		ClientConfigBridge.saveAndSyncToServer();
		sendToggleReminder(client, enabled ? "方块最边缘自动起跳：开启" : "方块最边缘自动起跳：关闭",
			enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY);
	}

	public static void toggleModEnabled(Minecraft client) {
		toggleModEnabled(client, true);
	}

	public static void toggleModEnabled(Minecraft client, boolean showReminder) {
		if (!requireEditable(client)) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean enabled = !cfg.isEnabled();
		cfg.setEnabled(enabled);
		ClientConfigBridge.saveAndSyncToServer();
		if (showReminder) {
			sendToggleReminder(client,
				enabled ? "DreamsMod 功能：已启用" : "DreamsMod 功能：已关闭",
				enabled ? ChatFormatting.GREEN : ChatFormatting.GOLD);
		}
	}

	/**
	 * Verifies that the server has DreamsMod installed with an active bidirectional channel.
	 * If not, closes any open DreamsMod UI and refuses wakeup with a clear red action-bar notice.
	 */
	public static boolean requireServerModReady(Minecraft client) {
		if (DreamsModClientNetworking.isServerModReady(client)) {
			return true;
		}
		DreamsModClientNetworking.closeAnyDreamsScreen(client);
		sendSecurityStatus(client, "[DreamsMod] 当前服务端未安装 DreamsMod，客户端已拒绝唤醒", ChatFormatting.RED);
		return false;
	}

	private static boolean requireEditable(Minecraft client) {
		if (!requireServerModReady(client)) {
			return false;
		}
		if (ClientConfigBridge.isClientAuthorized()) {
			return true;
		}
		sendSecurityStatus(client, "[DreamsMod] 未获服务端 /dreamsmod target 授权，仅 Dream 目标玩家可用", ChatFormatting.GOLD);
		return false;
	}

	/**
	 * Action-bar reminder for F7-F10 feature toggles; suppressed when {@code shortcut_notify} is off
	 * so players can silently toggle features without leaving on-screen overlay traces.
	 */
	private static void sendToggleReminder(Minecraft client, String text, ChatFormatting color) {
		if (!ClientConfigBridge.isShortcutNotifyEnabled()) {
			return;
		}
		sendOverlay(client, text, color);
	}

	/**
	 * Security / authorization refusal notice; ALWAYS shown regardless of {@code shortcut_notify}.
	 */
	private static void sendSecurityStatus(Minecraft client, String text, ChatFormatting color) {
		sendOverlay(client, text, color);
	}

	private static void sendOverlay(Minecraft client, String text, ChatFormatting color) {
		if (client != null && client.player != null) {
			client.player.sendOverlayMessage(Component.literal(text).withStyle(color));
		}
	}
}
