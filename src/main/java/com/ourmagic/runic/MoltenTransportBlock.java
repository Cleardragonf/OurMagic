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
    public MoltenTransportBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new MoltenTransportEntity(pos,state); }
    private static final net.minecraft.world.phys.shapes.VoxelShape FAUCET_SHAPE=
        net.minecraft.world.phys.shapes.Shapes.or(
            box(4,8,0,12,15,16),box(0,8,4,16,15,12),box(5,5,5,11,11,11),box(4,15,4,12,16,9));
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){
        return state.is(com.ourmagic.registry.ModBlocks.RUNIC_FAUCET.get())?FAUCET_SHAPE:super.getShape(state,level,pos,context);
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
