package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public record LootTableSummaryDto(
	Identifier tableId,
	String category,
	boolean dreamFeatured,
	@Nullable Identifier iconItemId,
	String mode,
	int totalVanillaWeight,
	List<VanillaLootEntrySummary> entries
) {
	public LootTableSummaryDto {
		category = category == null ? "other" : category;
		mode = VanillaLootEntrySummary.MODE_PROB.equals(mode) ? VanillaLootEntrySummary.MODE_PROB : VanillaLootEntrySummary.MODE_WEIGHT;
		totalVanillaWeight = Math.max(0, totalVanillaWeight);
		entries = entries == null ? List.of() : List.copyOf(entries);
	}

	public @Nullable VanillaLootEntrySummary findEntry(String entryKey) {
		for (VanillaLootEntrySummary entry : this.entries) {
			if (entry.entryKey().equals(entryKey)) {
				return entry;
			}
		}
		return null;
	}

	public static final StreamCodec<ByteBuf, LootTableSummaryDto> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			Identifier.STREAM_CODEC.encode(buf, value.tableId);
			ByteBufCodecs.STRING_UTF8.encode(buf, value.category);
			ByteBufCodecs.BOOL.encode(buf, value.dreamFeatured);
			ByteBufCodecs.BOOL.encode(buf, value.iconItemId != null);
			if (value.iconItemId != null) {
				Identifier.STREAM_CODEC.encode(buf, value.iconItemId);
			}
			ByteBufCodecs.BOOL.encode(buf, VanillaLootEntrySummary.MODE_PROB.equals(value.mode));
			ByteBufCodecs.VAR_INT.encode(buf, value.totalVanillaWeight);
			ByteBufCodecs.VAR_INT.encode(buf, value.entries.size());
			for (VanillaLootEntrySummary entry : value.entries) {
				VanillaLootEntrySummary.STREAM_CODEC.encode(buf, entry);
			}
		},
		buf -> {
			Identifier tableId = Identifier.STREAM_CODEC.decode(buf);
			String category = ByteBufCodecs.STRING_UTF8.decode(buf);
			boolean dreamFeatured = ByteBufCodecs.BOOL.decode(buf);
			Identifier iconItemId = ByteBufCodecs.BOOL.decode(buf) ? Identifier.STREAM_CODEC.decode(buf) : null;
			String mode = ByteBufCodecs.BOOL.decode(buf) ? VanillaLootEntrySummary.MODE_PROB : VanillaLootEntrySummary.MODE_WEIGHT;
			int totalVanillaWeight = ByteBufCodecs.VAR_INT.decode(buf);
			int count = ByteBufCodecs.VAR_INT.decode(buf);
			List<VanillaLootEntrySummary> entries = new ArrayList<>(Math.min(count, 512));
			for (int i = 0; i < count; i++) {
				entries.add(VanillaLootEntrySummary.STREAM_CODEC.decode(buf));
			}
			return new LootTableSummaryDto(tableId, category, dreamFeatured, iconItemId, mode, totalVanillaWeight, entries);
		}
	);
}
