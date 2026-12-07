package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: configured and currently occupied ventilation cells, each represented by one bit. */
public record VentMapPayload(int configuredMask, int occupiedMask, String occupantIcons, int lureCell) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<VentMapPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("vent_map"));
	public static final StreamCodec<ByteBuf, VentMapPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, VentMapPayload::configuredMask,
			ByteBufCodecs.VAR_INT, VentMapPayload::occupiedMask,
			ByteBufCodecs.STRING_UTF8, VentMapPayload::occupantIcons,
			ByteBufCodecs.VAR_INT, VentMapPayload::lureCell,
			VentMapPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
