package com.ourmagic.runic;

import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class AsuraStationBlock extends BaseEntityBlock {
    private final boolean pylon;
    public AsuraStationBlock(Properties p,boolean pylon){super(p);this.pylon=pylon;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new AsuraStationEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        if(level.isClientSide||pylon)return null;
        return (l,p,s,e)->{if(e instanceof AsuraStationEntity station)station.tickServer();};
    }
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||player.getItemInHand(hand).is(ModItems.MAGIC_LINKER.get()))return InteractionResult.PASS;
        if(!pylon&&AsuraConstructionGuide.handle(l,p,player,hand,AsuraConstructionGuide.Kind.PEDESTAL))return InteractionResult.sidedSuccess(l.isClientSide);
        if(!l.isClientSide&&l.getBlockEntity(p) instanceof AsuraStationEntity e){
            String message=pylon?e.pylonStatus(player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()):e.interact(player);
            player.displayClientMessage(Component.literal(message),false);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState old,Level l,BlockPos p,BlockState next,boolean moving){
        if(!old.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof AsuraStationEntity e){
            var item=e.take();
            if(!item.isEmpty())Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),item);
        }
        super.onRemove(old,l,p,next,moving);
    }
}
