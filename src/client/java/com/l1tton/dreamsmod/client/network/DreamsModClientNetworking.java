package com.l1tton.dreamsmod.client.network;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.network.SyncAuthStatePayload;
import com.l1tton.dreamsmod.network.SyncLootCatalogPayload;
import com.l1tton.dreamsmod.network.SyncPlayerConfigC2SPayload;
import com.l1tton.dreamsmod.network.TriggerVisualJumpPayload;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client-side Fabric networking handlers and visual jump callback registry.
 */
public final class DreamsModClientNetworking {
	private static final CopyOnWriteArrayList<Consumer<TriggerVisualJumpPayload>> VISUAL_JUMP_HANDLERS = new CopyOnWriteArrayList<>();

	private DreamsModClientNetworking() {
	}

	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(SyncAuthStatePayload.TYPE, (payload, context) ->
			context.client().execute(() -> {
				ClientConfigBridge.updateAuthState(
					payload.resolveAuthState(),
					payload.displayName(),
					payload.isMultiplayerOrPublished()
				);
				if (payload.isTarget()) {
					sendConfigToServer();
				}
			})
		);

		ClientPlayNetworking.registerGlobalReceiver(SyncLootCatalogPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientConfigBridge.setLootCatalog(payload.tables()))
		);

		ClientPlayNetworking.registerGlobalReceiver(TriggerVisualJumpPayload.TYPE, (payload, context) ->
			context.client().execute(() -> {
				if (ClientConfigBridge.isClientAuthorized()) {
					for (Consumer<TriggerVisualJumpPayload> handler : VISUAL_JUMP_HANDLERS) {
						handler.accept(payload);
					}
				}
			})
		);

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			client.execute(ClientConfigBridge::resetOnDisconnect)
		);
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
