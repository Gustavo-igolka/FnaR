package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client state for the Story Mode vendor scene. */
public record StoryShopStatePayload(String view, String vendor, String items, String dialogue,
		String message, String balance) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<StoryShopStatePayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("story_shop_state"));
	public static final StreamCodec<ByteBuf, StoryShopStatePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::view,
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::vendor,
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::items,
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::dialogue,
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::message,
			ByteBufCodecs.STRING_UTF8, StoryShopStatePayload::balance,
			StoryShopStatePayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
