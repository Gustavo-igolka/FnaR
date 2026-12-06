package com.gustavo.fnaf;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Пост охранника. ПКМ: ночь начинается, игрок встаёт на пост и не может двигаться. */
public class GuardPostBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

	public GuardPostBlock(Properties properties) {
		super(properties);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;

		if (NightManager.isRunning()) {
			sp.displayClientMessage(Component.literal("§cНочь уже идёт. Остановить: /fnaf stop"), true);
			return InteractionResult.CONSUME;
		}

		List<Animatronic> missing = NightManager.start(sl, sp, pos);
		if (!missing.isEmpty()) {
			StringBuilder sb = new StringBuilder("§eНет маршрута у: ");
			for (Animatronic a : missing) sb.append(a.title).append(" ");
			sp.sendSystemMessage(Component.literal(sb.toString()));
		}
		return InteractionResult.CONSUME;
	}
}
