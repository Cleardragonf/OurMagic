package com.ourmagic.block;

import com.ourmagic.block.entity.ArcaneBookshelfEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public class ArcaneBookshelfBlock extends BaseEntityBlock {
    public ArcaneBookshelfBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new ArcaneBookshelfEntity(pos,state);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        Direction facing=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if(hit.getDirection()!=facing || !(level.getBlockEntity(pos) instanceof ArcaneBookshelfEntity shelf))return InteractionResult.PASS;
        double x=hit.getLocation().x-pos.getX(),z=hit.getLocation().z-pos.getZ(),y=hit.getLocation().y-pos.getY();
        double across=switch(facing){case NORTH->1-x;case SOUTH->x;case WEST->z;case EAST->1-z;default->0;};
        int slot=(y>=0.5?0:3)+Math.max(0,Math.min(2,(int)(across*3)));
        if(!level.isClientSide){
            if(player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){
                var stored=shelf.book(slot);
                player.displayClientMessage(stored.isEmpty()?net.minecraft.network.chat.Component.literal("Empty shelf slot"):stored.getHoverName(),true);
            }else shelf.interact(slot,player,hand);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState old,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!old.is(next.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof ArcaneBookshelfEntity shelf)shelf.dropBooks();
        super.onRemove(old,level,pos,next,moving);
    }
}
