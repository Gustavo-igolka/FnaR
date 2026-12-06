package com.gustavo.fnaf;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Дверь офиса. Закрытая: сплошной блок, через него не пройти ни игроку, ни аниматронику.
 * Открытая: невидимая и проходимая. Ни к чему не привязана: ночь сама находит двери рядом с постом.
 */
public class OfficeDoorBlock extends Block {
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	private final boolean left;

	public OfficeDoorBlock(boolean left, Properties properties) {
		super(properties);
		this.left = left;
		this.registerDefaultState(this.stateDefinition.any().setValue(OPEN, false));
	}

	public boolean isLeft() {
		return left;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(OPEN);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return Shapes.block();
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
	}
}
