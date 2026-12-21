package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class MoltenTransportBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    public MoltenTransportBlock(Properties properties) { super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,net.minecraft.core.Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){
        var side=context.getClickedFace();
        return defaultBlockState().setValue(FACING,side.getAxis().isHorizontal()?side.getOpposite():context.getHorizontalDirection());
    }
    @Override public BlockState rotate(BlockState state,net.minecraft.world.level.block.Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override public BlockState mirror(BlockState state,net.minecraft.world.level.block.Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(FACING)));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new MoltenTransportEntity(pos,state); }
    private static net.minecraft.world.phys.shapes.VoxelShape faucetShape(net.minecraft.core.Direction facing){
        double[][] boxes={{5,8,0,11,14,2},{6,9,2,10,13,10},{6,6,6,10,10,10},{7,13,7,9,15,9},{5,15,7,11,16,9}};
        var shape=net.minecraft.world.phys.shapes.Shapes.empty();
        for(double[] b:boxes){
            double x=b[0],z=b[2],X=b[3],Z=b[5];
            var part=switch(facing){
                case EAST -> box(16-Z,b[1],x,16-z,b[4],X);
                case SOUTH -> box(16-X,b[1],16-Z,16-x,b[4],16-z);
                case WEST -> box(z,b[1],16-X,Z,b[4],16-x);
                default -> box(x,b[1],z,X,b[4],Z);
            };
            shape=net.minecraft.world.phys.shapes.Shapes.or(shape,part);
        }
        return shape;
    }
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){
        return state.is(com.ourmagic.registry.ModBlocks.RUNIC_FAUCET.get())?faucetShape(state.getValue(FACING)):super.getShape(state,level,pos,context);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide) return null;
        return (l,p,s,e)->{if(e instanceof MoltenTransportEntity transport) transport.tickServer();};
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND||!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MoltenTransportEntity transport)
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(transport.interact(player.isShiftKeyDown())),false);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
