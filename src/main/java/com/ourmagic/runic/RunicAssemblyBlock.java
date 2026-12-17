package com.ourmagic.runic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class RunicAssemblyBlock extends BaseEntityBlock {
    public RunicAssemblyBlock(Properties p){super(p);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RunicAssemblyEntity(p,s);}
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level l,BlockState s,net.minecraft.world.level.block.entity.BlockEntityType<T> t){
        return l.isClientSide?null:(level,pos,state,e)->{if(e instanceof RunicAssemblyEntity altar)altar.tickServer();};
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(AsuraConstructionGuide.handle(l,p,player,hand,AsuraConstructionGuide.Kind.ALTAR))return InteractionResult.sidedSuccess(l.isClientSide);
        if(player instanceof net.minecraft.server.level.ServerPlayer server&&l.getBlockEntity(p) instanceof RunicAssemblyEntity altar){
            if(altar.fusing()){
                server.displayClientMessage(net.minecraft.network.chat.Component.literal("Fusion in progress"),true);
                return InteractionResult.CONSUME;
            }
            if(altar.hasOutput()){
                if(player.getItemInHand(hand).isEmpty())altar.collect(player);
                else server.displayClientMessage(net.minecraft.network.chat.Component.literal("Collect the finished equipment with an empty hand"),true);
                return InteractionResult.CONSUME;
            }
            net.minecraftforge.network.NetworkHooks.openScreen(server,new net.minecraft.world.SimpleMenuProvider(
                (id,inventory,user)->new com.ourmagic.ui.RunicAssemblyMenu(id,inventory,p),
                net.minecraft.network.chat.Component.literal("Runic Assembly Altar")),buf->buf.writeBlockPos(p));
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof RunicAssemblyEntity altar)altar.dropParts();
        super.onRemove(s,l,p,next,moving);
    }
}
