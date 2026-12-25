package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.ClientAuthState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncAuthStatePayload(
	boolean isTarget,
	boolean isSingleplayerSolo,
	boolean isMultiplayerOrPublished,
	String displayName
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncAuthStatePayload> TYPE =
		new CustomPacketPayload.Type<>(DreamsMod.id("sync_auth_state"));

	public static final StreamCodec<ByteBuf, SyncAuthStatePayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, SyncAuthStatePayload::isTarget,
		ByteBufCodecs.BOOL, SyncAuthStatePayload::isSingleplayerSolo,
		ByteBufCodecs.BOOL, SyncAuthStatePayload::isMultiplayerOrPublished,
		ByteBufCodecs.STRING_UTF8, SyncAuthStatePayload::displayName,
		SyncAuthStatePayload::new
	);

	public ClientAuthState resolveAuthState() {
		if (!this.isTarget) {
			return ClientAuthState.MULTIPLAYER_READONLY;
		}
		return this.isSingleplayerSolo ? ClientAuthState.SINGLEPLAYER : ClientAuthState.MULTIPLAYER_TARGET;
	}

	@Override
	public CustomPacketPayload.Type<SyncAuthStatePayload> type() {
		return TYPE;
	}
}
