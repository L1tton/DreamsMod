package com.l1tton.dreamsmod;

import com.l1tton.dreamsmod.command.DreamsModCommand;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.feature.evidence.EvidenceModuleBootstrap;
import com.l1tton.dreamsmod.feature.loot.LootModuleBootstrap;
import com.l1tton.dreamsmod.feature.movement.MovementModuleBootstrap;
import com.l1tton.dreamsmod.feature.reach.ReachModuleBootstrap;
import com.l1tton.dreamsmod.feature.rng.RngModuleBootstrap;
import com.l1tton.dreamsmod.network.DreamsModNetworking;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DreamsMod implements ModInitializer {
	public static final String MOD_ID = "dreamsmod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Initialize authoritative option registry first
		int optionCount = OptionRegistry.allOptions().size();

		// Core networking, commands, and server lifecycle hooks
		DreamsModNetworking.registerCommon();
		DreamsModCommand.register();

		ServerLifecycleEvents.SERVER_STARTED.register(TargetPlayerManager::onServerStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(TargetPlayerManager::onServerStopped);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				TargetPlayerManager.onDataPackReloaded(server);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(TargetPlayerManager::onEndServerTick);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			TargetPlayerManager.onPlayerJoin(handler.getPlayer(), server)
		);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			TargetPlayerManager.onPlayerDisconnect(handler.getPlayer())
		);
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
			TargetPlayerManager.onPlayerRespawn(newPlayer)
		);

		// Feature module hooks (each module fills its own bootstrap stub)
		MovementModuleBootstrap.init();
		LootModuleBootstrap.init();
		RngModuleBootstrap.init();
		ReachModuleBootstrap.init();
		EvidenceModuleBootstrap.init();

		LOGGER.info("DreamsMod initialized ({} options across {} modules).", optionCount, OptionRegistry.modules().size());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
