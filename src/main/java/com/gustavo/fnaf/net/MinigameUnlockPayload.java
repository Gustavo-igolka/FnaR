package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client bit mask of permanently unlocked Story Mode minigames. */
public record MinigameUnlockPayload(int unlockedMask) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<MinigameUnlockPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("minigame_unlocks"));
	public static final StreamCodec<ByteBuf, MinigameUnlockPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MinigameUnlockPayload::unlockedMask,
			MinigameUnlockPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
