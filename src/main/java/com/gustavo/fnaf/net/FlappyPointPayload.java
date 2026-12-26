package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server notification that the Flappy Bird player passed an obstacle. */
public record FlappyPointPayload() implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<FlappyPointPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("flappy_point"));
	public static final StreamCodec<ByteBuf, FlappyPointPayload> CODEC =
			StreamCodec.unit(new FlappyPointPayload());

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
