package com.ourmagic.runic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class RunicCastingBlock extends BaseEntityBlock {
    public RunicCastingBlock(Properties p){super(p);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RunicCastingEntity(p,s);}
    @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter l,BlockPos p,net.minecraft.world.phys.shapes.CollisionContext c){
        if(s.is(com.ourmagic.registry.ModBlocks.RUNIC_CASTING_BASIN.get()))return net.minecraft.world.phys.shapes.Shapes.or(box(1,0,1,15,3,15),box(0,3,0,3,15,16),box(13,3,0,16,15,16),box(3,3,0,13,15,3),box(3,3,13,13,15,16));
        return net.minecraft.world.phys.shapes.Shapes.or(box(1,0,1,15,2,15),box(2,2,2,5,12,5),box(11,2,2,14,12,5),box(2,2,11,5,12,14),box(11,2,11,14,12,14),box(0,12,0,16,16,16));
    }
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return l.isClientSide?null:(level,pos,state,e)->{if(e instanceof RunicCastingEntity c)c.tickServer();};
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand h,BlockHitResult hit){
        if(h!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!l.isClientSide&&l.getBlockEntity(p) instanceof RunicCastingEntity c)
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(c.interact(player,h)),false);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof RunicCastingEntity c)c.dropItems();
        super.onRemove(s,l,p,next,moving);
    }
}
