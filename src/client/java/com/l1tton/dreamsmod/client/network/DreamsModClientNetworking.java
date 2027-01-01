package com.l1tton.dreamsmod.client.network;

import com.l1tton.dreamsmod.client.gui.screen.DreamsBaseScreen;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.network.SyncAuthStatePayload;
import com.l1tton.dreamsmod.network.SyncLootCatalogPayload;
import com.l1tton.dreamsmod.network.SyncPlayerConfigC2SPayload;
import com.l1tton.dreamsmod.network.TriggerVisualJumpPayload;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/**
 * Client-side Fabric networking handlers, connection lifecycle reset hooks,
 * bidirectional channel verification, and visual jump callback registry.
 */
public final class DreamsModClientNetworking {
	private static final CopyOnWriteArrayList<Consumer<TriggerVisualJumpPayload>> VISUAL_JUMP_HANDLERS = new CopyOnWriteArrayList<>();

	private DreamsModClientNetworking() {
	}

	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(SyncAuthStatePayload.TYPE, (payload, context) -> {
			Minecraft client = context.client();
			client.execute(() -> {
				if (client.getConnection() == null || !ClientPlayNetworking.canSend(SyncPlayerConfigC2SPayload.TYPE)) {
					resetSessionState(client);
					return;
				}
				ClientConfigBridge.updateAuthState(
					payload.resolveAuthState(),
					payload.displayName(),
					payload.isMultiplayerOrPublished()
				);
				if (ClientConfigBridge.isClientAuthorized()) {
					sendConfigToServer();
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SyncLootCatalogPayload.TYPE, (payload, context) -> {
			Minecraft client = context.client();
			client.execute(() -> {
				if (!isServerModReady(client) || !ClientConfigBridge.isClientAuthorized()) {
					return;
				}
				ClientConfigBridge.setLootCatalog(payload.tables(), payload.smeltableOutputIds());
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(TriggerVisualJumpPayload.TYPE, (payload, context) -> {
			Minecraft client = context.client();
			client.execute(() -> {
				if (!isServerModReady(client) || !ClientConfigBridge.isFunctionalityEnabled()) {
					return;
				}
				for (Consumer<TriggerVisualJumpPayload> handler : VISUAL_JUMP_HANDLERS) {
					handler.accept(payload);
				}
			});
		});

		// Reset synchronously across all session boundaries (including BungeeCord/Velocity PLAY -> CONFIGURATION)
		ClientConfigurationConnectionEvents.INIT.register((handler, client) ->
			resetSessionState(client)
		);
		ClientPlayConnectionEvents.INIT.register((handler, client) ->
			resetSessionState(client)
		);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			resetSessionState(client)
		);

		// Watchdog fallback: if the bidirectional DreamsMod channel disappears mid-session, revoke immediately
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean modded = ClientConfigBridge.isServerModded();
			boolean channelReady = client.getConnection() != null
				&& ClientPlayNetworking.canSend(SyncPlayerConfigC2SPayload.TYPE);
			if (modded && !channelReady) {
				resetSessionState(client);
			} else if (!modded && client.gui != null && client.gui.screen() instanceof DreamsBaseScreen) {
				client.gui.setScreen(null);
			}
		});
	}

	/**
	 * Verifies that the client is currently connected to a server with DreamsMod installed:
	 * both the verified S2C auth handshake completed (non-{@code UNMODDED_SERVER}) AND the
	 * server's bidirectional C2S {@code dreamsmod:sync_player_config} channel is active.
	 */
	public static boolean isServerModReady(@Nullable Minecraft client) {
		return client != null
			&& client.getConnection() != null
			&& ClientConfigBridge.isServerModded()
			&& ClientPlayNetworking.canSend(SyncPlayerConfigC2SPayload.TYPE);
	}

	/**
	 * Immediately closes any open {@link DreamsBaseScreen} directly via {@code setScreen(null)}
	 * (never {@code onClose()}, which would pop sub-screens back to {@code DreamsHubScreen}).
	 */
	public static void closeAnyDreamsScreen(@Nullable Minecraft client) {
		if (client == null) {
			return;
		}
		Runnable closeTask = () -> {
			if (client.gui != null && client.gui.screen() instanceof DreamsBaseScreen) {
				client.gui.setScreen(null);
			}
		};
		if (client.isSameThread()) {
			closeTask.run();
		} else {
			client.execute(closeTask);
		}
	}

	private static void resetSessionState(@Nullable Minecraft client) {
		ClientConfigBridge.resetOnDisconnect();
		if (client == null) {
			return;
		}
		Runnable closeTask = () -> {
			if (!ClientConfigBridge.isServerModded()
				&& client.gui != null
				&& client.gui.screen() instanceof DreamsBaseScreen) {
				client.gui.setScreen(null);
			}
		};
		if (client.isSameThread()) {
			closeTask.run();
		} else {
			client.execute(closeTask);
		}
	}

	public static void registerVisualJumpHandler(Consumer<TriggerVisualJumpPayload> handler) {
		if (handler != null) {
			VISUAL_JUMP_HANDLERS.add(handler);
		}
	}

	public static void sendConfigToServer() {
		if (!ClientConfigBridge.isClientAuthorized()) {
			return;
		}
		if (ClientPlayNetworking.canSend(SyncPlayerConfigC2SPayload.TYPE)) {
			ClientPlayNetworking.send(new SyncPlayerConfigC2SPayload(ClientConfigBridge.getConfig().copy()));
		}
	}
}
