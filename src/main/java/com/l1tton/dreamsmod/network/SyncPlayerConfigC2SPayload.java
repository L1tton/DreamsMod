package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncPlayerConfigC2SPayload(PlayerDreamsConfig config) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncPlayerConfigC2SPayload> TYPE =
		new CustomPacketPayload.Type<>(DreamsMod.id("sync_player_config"));

	public static final StreamCodec<ByteBuf, SyncPlayerConfigC2SPayload> STREAM_CODEC = StreamCodec.composite(
		PlayerDreamsConfig.STREAM_CODEC, SyncPlayerConfigC2SPayload::config,
		SyncPlayerConfigC2SPayload::new
	);

	@Override
	public CustomPacketPayload.Type<SyncPlayerConfigC2SPayload> type() {
		return TYPE;
	}
}
