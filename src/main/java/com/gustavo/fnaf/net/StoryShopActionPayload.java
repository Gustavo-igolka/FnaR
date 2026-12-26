package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server action from the Story Mode vendor scene. */
public record StoryShopActionPayload(String action, String item) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<StoryShopActionPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("story_shop_action"));
	public static final StreamCodec<ByteBuf, StoryShopActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, StoryShopActionPayload::action,
			ByteBufCodecs.STRING_UTF8, StoryShopActionPayload::item,
			StoryShopActionPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }
}
