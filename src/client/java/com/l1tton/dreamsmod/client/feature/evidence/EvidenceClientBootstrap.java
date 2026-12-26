package com.l1tton.dreamsmod.client.feature.evidence;

import com.l1tton.dreamsmod.client.network.DreamsModClientNetworking;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * Client bootstrap for the {@code evidence} module.
 * Invoked once during {@code DreamsModClient.onInitializeClient()}.
 */
public final class EvidenceClientBootstrap {
	private EvidenceClientBootstrap() {
	}

	public static void initClient() {
		ClientConfigBridge.addClientChangeListener(EvidenceClientController::syncCoordShieldState);
		ClientConfigBridge.setVisualRefreshAction(EvidenceClientController::refreshVisualCaches);
		DreamsModClientNetworking.registerVisualJumpHandler(EvidenceClientController::handleVisualJump);

		ClientConfigurationConnectionEvents.INIT.register((handler, client) ->
			EvidenceClientController.onWorldDisconnect()
		);
		ClientPlayConnectionEvents.INIT.register((handler, client) ->
			EvidenceClientController.onWorldDisconnect()
		);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
			client.execute(EvidenceClientController::onWorldJoin)
		);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			EvidenceClientController.onWorldDisconnect()
		);
		ClientTickEvents.END_CLIENT_TICK.register(EvidenceClientController::onEndClientTick);
	}
}
