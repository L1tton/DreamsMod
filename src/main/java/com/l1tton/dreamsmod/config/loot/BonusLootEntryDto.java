package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record BonusLootEntryDto(
	Identifier itemId,
	int weight,
	int minCount,
	int maxCount,
	Map<Identifier, Integer> enchantments
) {
	public BonusLootEntryDto {
		weight = Math.max(1, weight);
		minCount = Math.max(1, minCount);
		maxCount = Math.max(minCount, maxCount);
		if (enchantments == null || enchantments.isEmpty()) {
			enchantments = Map.of();
		} else {
			TreeMap<Identifier, Integer> sorted = new TreeMap<>();
			enchantments.forEach((k, v) -> {
				if (k != null && v != null && v > 0) {
					sorted.put(k, v);
				}
			});
			enchantments = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
		}
	}

	public static final StreamCodec<ByteBuf, BonusLootEntryDto> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			Identifier.STREAM_CODEC.encode(buf, value.itemId);
			ByteBufCodecs.VAR_INT.encode(buf, value.weight);
			ByteBufCodecs.VAR_INT.encode(buf, value.minCount);
			ByteBufCodecs.VAR_INT.encode(buf, value.maxCount);
			ByteBufCodecs.VAR_INT.encode(buf, value.enchantments.size());
			for (Map.Entry<Identifier, Integer> entry : value.enchantments.entrySet()) {
				Identifier.STREAM_CODEC.encode(buf, entry.getKey());
				ByteBufCodecs.VAR_INT.encode(buf, entry.getValue());
			}
		},
		buf -> {
			Identifier itemId = Identifier.STREAM_CODEC.decode(buf);
			int weight = ByteBufCodecs.VAR_INT.decode(buf);
			int minCount = ByteBufCodecs.VAR_INT.decode(buf);
			int maxCount = ByteBufCodecs.VAR_INT.decode(buf);
			int enchCount = ByteBufCodecs.VAR_INT.decode(buf);
			Map<Identifier, Integer> enchants = new LinkedHashMap<>();
			for (int i = 0; i < enchCount; i++) {
				Identifier enchId = Identifier.STREAM_CODEC.decode(buf);
				int level = ByteBufCodecs.VAR_INT.decode(buf);
				enchants.put(enchId, level);
			}
			return new BonusLootEntryDto(itemId, weight, minCount, maxCount, enchants);
		}
	);
}
