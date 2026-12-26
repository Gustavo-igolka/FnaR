package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the player's completed 81-cell Sudoku grid. */
public record SudokuSubmitPayload(String board) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SudokuSubmitPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("sudoku_submit"));
	public static final StreamCodec<ByteBuf, SudokuSubmitPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SudokuSubmitPayload::board,
			SudokuSubmitPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
