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
