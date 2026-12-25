package com.l1tton.dreamsmod.client;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientBootstrap;
import com.l1tton.dreamsmod.client.feature.loot.LootClientBootstrap;
import com.l1tton.dreamsmod.client.feature.movement.MovementClientBootstrap;
import com.l1tton.dreamsmod.client.feature.reach.ReachClientBootstrap;
import com.l1tton.dreamsmod.client.gui.GuiClientBootstrap;
import com.l1tton.dreamsmod.client.network.DreamsModClientNetworking;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.DreamsConfigStorage;
import net.fabricmc.api.ClientModInitializer;

public class DreamsModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Load local client config from config/dreamsmod.json
		ClientConfigBridge.getConfig().copyFrom(DreamsConfigStorage.load());
		ClientConfigBridge.setSyncToServerAction(DreamsModClientNetworking::sendConfigToServer);

		// Register S2C payload receivers & disconnect cleanup
		DreamsModClientNetworking.registerClient();

		// Client feature module hooks (each module fills its own bootstrap stub)
		MovementClientBootstrap.initClient();
		LootClientBootstrap.initClient();
		ReachClientBootstrap.initClient();
		EvidenceClientBootstrap.initClient();
		GuiClientBootstrap.initClient();

		DreamsMod.LOGGER.info("DreamsMod client initialized.");
	}
}
