package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Клиент -> сервер: действие охранника. 0 левая дверь, 1 правая дверь, 2 маска, 3 камеры, 4 фонарик, 7 планшет, 8 вентиляция, 9 камеры. */
public record ActionPayload(int action) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ActionPayload> TYPE = new CustomPacketPayload.Type<>(FnaR.id("action"));
	public static final StreamCodec<ByteBuf, ActionPayload> CODEC =
			ByteBufCodecs.VAR_INT.map(ActionPayload::new, ActionPayload::action);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
