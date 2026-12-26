package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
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
	public static final int MAX_WEIGHT = 100_000;
	public static final int MAX_COUNT = 64;
	public static final int MAX_ENCHANT_LEVEL = 255;
	private static final int MAX_WIRE_ENCHANTMENTS = 32;

	public BonusLootEntryDto {
		weight = Math.clamp(weight, 1, MAX_WEIGHT);
		minCount = Math.clamp(minCount, 1, MAX_COUNT);
		maxCount = Math.clamp(maxCount, minCount, MAX_COUNT);
		if (enchantments == null || enchantments.isEmpty()) {
			enchantments = Map.of();
		} else {
			TreeMap<Identifier, Integer> sorted = new TreeMap<>();
			for (Map.Entry<Identifier, Integer> entry : enchantments.entrySet()) {
				if (sorted.size() >= MAX_WIRE_ENCHANTMENTS) {
					break;
				}
				Identifier k = entry.getKey();
				Integer v = entry.getValue();
				if (k != null && v != null && v > 0) {
					sorted.put(k, Math.min(v, MAX_ENCHANT_LEVEL));
				}
			}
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
			if (enchCount < 0 || enchCount > MAX_WIRE_ENCHANTMENTS) {
				throw new DecoderException("Invalid bonus loot enchantment count: " + enchCount);
			}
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
