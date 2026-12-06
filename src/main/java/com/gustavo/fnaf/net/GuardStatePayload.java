package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Сервер -> клиент: игрок сейчас охранник (включаются клавиши A, D, W, S, Z). */
public record GuardStatePayload(boolean on) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<GuardStatePayload> TYPE = new CustomPacketPayload.Type<>(FnaR.id("guard_state"));
	public static final StreamCodec<ByteBuf, GuardStatePayload> CODEC =
			ByteBufCodecs.BOOL.map(GuardStatePayload::new, GuardStatePayload::on);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
