package com.l1tton.dreamsmod.config;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record InfDistanceValue(boolean infinite, double value) {
	public InfDistanceValue {
		value = Double.isFinite(value) ? value : 0.0;
	}

	public boolean equalsApprox(InfDistanceValue other) {
		if (other == null) {
			return false;
		}
		return this.infinite == other.infinite && Math.abs(this.value - other.value) < 1.0E-6;
	}

	public InfDistanceValue withInfinite(boolean newInfinite) {
		return new InfDistanceValue(newInfinite, this.value);
	}

	public InfDistanceValue withValue(double newValue) {
		return new InfDistanceValue(this.infinite, newValue);
	}

	public static final StreamCodec<ByteBuf, InfDistanceValue> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, InfDistanceValue::infinite,
		ByteBufCodecs.DOUBLE, InfDistanceValue::value,
		InfDistanceValue::new
	);
}
