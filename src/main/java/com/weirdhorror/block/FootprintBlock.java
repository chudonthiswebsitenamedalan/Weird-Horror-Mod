package com.weirdhorror.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A print on the ground that fades after a minute. */
public class FootprintBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty SNOW = BooleanProperty.create("snow");

    public FootprintBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SNOW, false));
    }

    /** Puts a print at pos if the spot is empty or thin snow (the snow comes back later). */
    public static void stamp(ServerLevel level, BlockPos pos, Block print, Direction facing) {
        BlockState old = level.getBlockState(pos);
        boolean snow = old.is(Blocks.SNOW) && old.getValue(BlockStateProperties.LAYERS) == 1;
        if (!old.isAir() && !snow) return;
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return;
        level.setBlock(pos, print.defaultBlockState().setValue(FACING, facing).setValue(SNOW, snow), 3);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, SNOW); }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return Block.box(0, 0, 0, 16, 1, 16);
    }

    @Override
    public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, 20 * 60);
    }

    @Override
    public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
        level.setBlock(pos, s.getValue(SNOW) ? Blocks.SNOW.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (dir == Direction.DOWN && !other.isFaceSturdy(level, otherPos, Direction.UP)) return Blocks.AIR.defaultBlockState();
        return s;
    }
}
