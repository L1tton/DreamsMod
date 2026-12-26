package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncLootCatalogPayload(List<LootTableSummaryDto> tables) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncLootCatalogPayload> TYPE =
		new CustomPacketPayload.Type<>(DreamsMod.id("sync_loot_catalog"));

	public SyncLootCatalogPayload {
		tables = tables == null ? List.of() : List.copyOf(tables);
	}

	private static final int MAX_WIRE_TABLES = 16384;

	public static final StreamCodec<ByteBuf, SyncLootCatalogPayload> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			ByteBufCodecs.VAR_INT.encode(buf, value.tables.size());
			for (LootTableSummaryDto dto : value.tables) {
				LootTableSummaryDto.STREAM_CODEC.encode(buf, dto);
			}
		},
		buf -> {
			int count = ByteBufCodecs.VAR_INT.decode(buf);
			if (count < 0 || count > MAX_WIRE_TABLES) {
				throw new DecoderException("Invalid loot catalog size: " + count);
			}
			List<LootTableSummaryDto> list = new ArrayList<>(Math.min(count, 4096));
			for (int i = 0; i < count; i++) {
				list.add(LootTableSummaryDto.STREAM_CODEC.decode(buf));
			}
			return new SyncLootCatalogPayload(list);
		}
	);

	@Override
	public CustomPacketPayload.Type<SyncLootCatalogPayload> type() {
		return TYPE;
	}
}
