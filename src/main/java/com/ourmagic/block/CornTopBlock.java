package com.ourmagic.block;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.entity.player.Player;

public final class CornTopBlock extends Block {
    public static final BooleanProperty MATURE = BooleanProperty.create("mature");
    public CornTopBlock(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(MATURE,false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(MATURE); }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getBlockState(pos.below()).is(ModBlocks.CORN_CROP.get()); }
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state,level,pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state,direction,neighbor,level,pos,neighborPos);
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockState(pos.below()).is(ModBlocks.CORN_CROP.get())) level.destroyBlock(pos.below(), !player.isCreative(), player);
        super.playerWillDestroy(level,pos,state,player);
    }
}
