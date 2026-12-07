package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: place the single ventilation audio lure on a grid cell. */
public record VentLurePlacePayload(int cell) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<VentLurePlacePayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("vent_lure_place"));
	public static final StreamCodec<ByteBuf, VentLurePlacePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, VentLurePlacePayload::cell,
			VentLurePlacePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
