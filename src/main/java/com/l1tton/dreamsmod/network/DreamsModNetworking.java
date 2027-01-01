package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Common networking payload registration (Fabric API 26.4) and server-side dispatch helpers.
 */
public final class DreamsModNetworking {
	private static final int MAX_CONFIG_PAYLOAD_BYTES = 2 * 1024 * 1024;
	private static final int MAX_LOOT_CATALOG_BYTES = 4 * 1024 * 1024;

	private DreamsModNetworking() {
	}

	public static void registerCommon() {
		// S2C payloads
		PayloadTypeRegistry.clientboundPlay().register(SyncAuthStatePayload.TYPE, SyncAuthStatePayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().registerLarge(SyncLootCatalogPayload.TYPE, SyncLootCatalogPayload.STREAM_CODEC, MAX_LOOT_CATALOG_BYTES);
		PayloadTypeRegistry.clientboundPlay().register(TriggerVisualJumpPayload.TYPE, TriggerVisualJumpPayload.STREAM_CODEC);

		// C2S payloads
		PayloadTypeRegistry.serverboundPlay().registerLarge(SyncPlayerConfigC2SPayload.TYPE, SyncPlayerConfigC2SPayload.STREAM_CODEC, MAX_CONFIG_PAYLOAD_BYTES);

		// C2S receiver: strictly gate against server targetPlayers whitelist
		ServerPlayNetworking.registerGlobalReceiver(SyncPlayerConfigC2SPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (TargetPlayerManager.isTarget(player)) {
				TargetPlayerManager.updateServerConfig(player, payload.config());
			}
		});
	}

	public static void sendAuthState(
		ServerPlayer player,
		boolean isTarget,
		boolean isSingleplayerSolo,
		boolean isMultiplayerOrPublished,
		String displayName
	) {
		if (player != null && ServerPlayNetworking.canSend(player, SyncAuthStatePayload.TYPE)) {
			ServerPlayNetworking.send(player, new SyncAuthStatePayload(
				isTarget, isSingleplayerSolo, isMultiplayerOrPublished, displayName == null ? "" : displayName
			));
		}
	}

	public static void sendLootCatalog(
		ServerPlayer player,
		List<LootTableSummaryDto> tables,
		List<Identifier> smeltableOutputIds
	) {
		if (player != null && ServerPlayNetworking.canSend(player, SyncLootCatalogPayload.TYPE)) {
			ServerPlayNetworking.send(player, new SyncLootCatalogPayload(tables, smeltableOutputIds));
		}
	}

	public static void sendVisualJump(ServerPlayer player, boolean jumpVisuals, boolean resetF3Yaw) {
		if (player != null && ServerPlayNetworking.canSend(player, TriggerVisualJumpPayload.TYPE)) {
			ServerPlayNetworking.send(player, new TriggerVisualJumpPayload(jumpVisuals, resetF3Yaw));
		}
	}
}
