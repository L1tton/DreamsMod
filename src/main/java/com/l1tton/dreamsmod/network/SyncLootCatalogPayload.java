package com.l1tton.dreamsmod.network;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.SmeltableItemCatalog;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SyncLootCatalogPayload(
	List<LootTableSummaryDto> tables,
	List<Identifier> smeltableOutputIds
) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SyncLootCatalogPayload> TYPE =
		new CustomPacketPayload.Type<>(DreamsMod.id("sync_loot_catalog"));

	private static final int MAX_WIRE_TABLES = 16384;
	public static final int MAX_SMELTABLE_ITEMS = SmeltableItemCatalog.MAX_SMELTABLE_ITEMS;

	public SyncLootCatalogPayload {
		tables = tables == null ? List.of() : List.copyOf(tables);
		smeltableOutputIds = smeltableOutputIds == null ? List.of() : List.copyOf(smeltableOutputIds);
	}

	public static final StreamCodec<ByteBuf, SyncLootCatalogPayload> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			ByteBufCodecs.VAR_INT.encode(buf, value.tables.size());
			for (LootTableSummaryDto dto : value.tables) {
				LootTableSummaryDto.STREAM_CODEC.encode(buf, dto);
			}
			int smeltableCount = Math.min(value.smeltableOutputIds.size(), MAX_SMELTABLE_ITEMS);
			ByteBufCodecs.VAR_INT.encode(buf, smeltableCount);
			for (int i = 0; i < smeltableCount; i++) {
				Identifier.STREAM_CODEC.encode(buf, value.smeltableOutputIds.get(i));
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
			int smeltableCount = ByteBufCodecs.VAR_INT.decode(buf);
			if (smeltableCount < 0 || smeltableCount > MAX_SMELTABLE_ITEMS) {
				throw new DecoderException("Invalid smeltable item catalog size: " + smeltableCount);
			}
			List<Identifier> smeltable = new ArrayList<>(Math.min(smeltableCount, 512));
			for (int i = 0; i < smeltableCount; i++) {
				smeltable.add(Identifier.STREAM_CODEC.decode(buf));
			}
			return new SyncLootCatalogPayload(list, smeltable);
		}
	);

	@Override
	public CustomPacketPayload.Type<SyncLootCatalogPayload> type() {
		return TYPE;
	}
}
