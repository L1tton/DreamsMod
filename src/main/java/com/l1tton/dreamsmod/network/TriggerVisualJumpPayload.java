package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.DreamsMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Sent S2C when a container/inventory close anomaly fires on the server.
 * {@code jumpVisuals} triggers one-shot HUD jitter / cloud jump / glint jump (unless disabled),
 * {@code resetF3Yaw} unwinds accumulated F3 Yaw by 360*k degrees back into [-180, 180).
 */
public record TriggerVisualJumpPayload(
	boolean jumpVisuals,
	boolean resetF3Yaw
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<TriggerVisualJumpPayload> TYPE =
		new CustomPacketPayload.Type<>(DreamsMod.id("trigger_visual_jump"));

	public static final StreamCodec<ByteBuf, TriggerVisualJumpPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, TriggerVisualJumpPayload::jumpVisuals,
		ByteBufCodecs.BOOL, TriggerVisualJumpPayload::resetF3Yaw,
		TriggerVisualJumpPayload::new
	);

	@Override
	public CustomPacketPayload.Type<TriggerVisualJumpPayload> type() {
		return TYPE;
	}
}
