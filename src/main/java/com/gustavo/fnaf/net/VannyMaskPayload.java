package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: visual state of the temporary V.A.N.N.Y mask item. */
public record VannyMaskPayload(boolean active) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<VannyMaskPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("vanny_mask"));
	public static final StreamCodec<ByteBuf, VannyMaskPayload> CODEC =
			ByteBufCodecs.BOOL.map(VannyMaskPayload::new, VannyMaskPayload::active);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
