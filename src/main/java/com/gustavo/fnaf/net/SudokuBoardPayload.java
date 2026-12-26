package com.gustavo.fnaf.net;

import com.gustavo.fnaf.FnaR;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: a fresh 81-cell Sudoku puzzle; zeroes represent empty cells. */
public record SudokuBoardPayload(String puzzle) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SudokuBoardPayload> TYPE =
			new CustomPacketPayload.Type<>(FnaR.id("sudoku_board"));
	public static final StreamCodec<ByteBuf, SudokuBoardPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, SudokuBoardPayload::puzzle,
			SudokuBoardPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
