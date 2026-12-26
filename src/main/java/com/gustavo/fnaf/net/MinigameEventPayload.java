package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server minigame event. game: 1 pizza, 2 snake. event: 0 reset, 1 scored item, 2 pizza bomb. */
public record MinigameEventPayload(int game, int event) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<MinigameEventPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("minigame_event"));
	public static final StreamCodec<ByteBuf, MinigameEventPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MinigameEventPayload::game,
			ByteBufCodecs.VAR_INT, MinigameEventPayload::event,
			MinigameEventPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
