package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Сервер -> клиент: переключение камеры игрока на точку наблюдения. */
public record CameraViewPayload(boolean active, int entityId) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CameraViewPayload> TYPE = new CustomPacketPayload.Type<>(FnaR.id("camera_view"));
	public static final StreamCodec<ByteBuf, CameraViewPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, CameraViewPayload::active,
				ByteBufCodecs.VAR_INT, CameraViewPayload::entityId,
				CameraViewPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
