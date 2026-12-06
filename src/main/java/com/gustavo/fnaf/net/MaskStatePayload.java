package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Сервер -> клиент: состояние маски охранника для экранного наложения. */
public record MaskStatePayload(boolean on) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<MaskStatePayload> TYPE = new CustomPacketPayload.Type<>(FnaR.id("mask_state"));
	public static final StreamCodec<ByteBuf, MaskStatePayload> CODEC =
			ByteBufCodecs.BOOL.map(MaskStatePayload::new, MaskStatePayload::on);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
