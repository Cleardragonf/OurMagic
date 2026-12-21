package com.ourmagic.block;

import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

public final class TrellisBlock extends Block {
    // 0 empty, 1 tomato growing, 2 tomato ripe, 3 cucumber growing, 4 cucumber ripe
    public static final IntegerProperty VINE = IntegerProperty.create("vine",0,4);
    public TrellisBlock(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(VINE,0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(VINE); }
    private int cropKind(LevelAccessor level, BlockPos pos) {
        BlockState root=level.getBlockState(pos.below());
        if(root.is(ModBlocks.TOMATO_CROP.get())) return 1;
        if(root.is(ModBlocks.CUCUMBER_CROP.get())) return 3;
        return 0;
    }
    @Override public boolean isRandomlyTicking(BlockState state) { return true; }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int kind=cropKind(level,pos), vine=state.getValue(VINE);
        if(kind==0) { if(vine!=0) level.setBlock(pos,state.setValue(VINE,0),3); return; }
        BlockState root=level.getBlockState(pos.below());
        if(root.getValue(net.minecraft.world.level.block.CropBlock.AGE)<4 || level.getRawBrightness(pos,0)<9) return;
        if(vine!=kind && vine!=kind+1) level.setBlock(pos,state.setValue(VINE,kind),3);
        else if(vine==kind && random.nextInt(4)==0) level.setBlock(pos,state.setValue(VINE,kind+1),3);
    }
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if(direction==Direction.DOWN && cropKind(level,pos)==0) return state.setValue(VINE,0);
        return super.updateShape(state,direction,neighbor,level,pos,neighborPos);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int vine=state.getValue(VINE);
        if(!player.getItemInHand(hand).isEmpty() || (vine!=2 && vine!=4) || cropKind(level,pos)!=vine-1) return InteractionResult.PASS;
        if(!level.isClientSide) {
            level.setBlock(pos,state.setValue(VINE,vine-1),3);
            popResource(level,pos,new ItemStack(vine==2?ModItems.TOMATO.get():ModItems.CUCUMBER.get(),1+level.random.nextInt(2)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
