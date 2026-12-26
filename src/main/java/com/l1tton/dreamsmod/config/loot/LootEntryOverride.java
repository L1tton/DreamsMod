package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record LootEntryOverride(
	int weight,
	float prob,
	int minCount,
	int maxCount
) {
	public static final int MAX_WEIGHT = 100_000;
	public static final int MAX_COUNT = 64;

	public LootEntryOverride {
		weight = Math.clamp(weight, 0, MAX_WEIGHT);
		prob = Float.isFinite(prob) ? Math.clamp(prob, 0.0F, 100.0F) : 0.0F;
		minCount = Math.clamp(minCount, 0, MAX_COUNT);
		maxCount = Math.clamp(maxCount, minCount, MAX_COUNT);
	}

	public static LootEntryOverride ofWeight(int weight, int minCount, int maxCount) {
		return new LootEntryOverride(weight, 0.0F, minCount, maxCount);
	}

	public static LootEntryOverride ofProb(float prob, int minCount, int maxCount) {
		return new LootEntryOverride(1, prob, minCount, maxCount);
	}

	public boolean matchesApprox(LootEntryOverride other, boolean probMode) {
		if (other == null) {
			return false;
		}
		if (this.minCount != other.minCount || this.maxCount != other.maxCount) {
			return false;
		}
		if (probMode) {
			return Math.abs(this.prob - other.prob) < 0.01F;
		}
		return this.weight == other.weight;
	}

	public static final StreamCodec<ByteBuf, LootEntryOverride> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, LootEntryOverride::weight,
		ByteBufCodecs.FLOAT, LootEntryOverride::prob,
		ByteBufCodecs.VAR_INT, LootEntryOverride::minCount,
		ByteBufCodecs.VAR_INT, LootEntryOverride::maxCount,
		LootEntryOverride::new
	);
}
