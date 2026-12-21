package com.ourmagic.block;
import com.ourmagic.block.entity.HerbDryingRackEntity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class HerbDryingRackBlock extends Block implements EntityBlock {
    public HerbDryingRackBlock(Properties p){super(p);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(1,0,1,15,15,15);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new HerbDryingRackEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide||t!=ModBlockEntities.HERB_DRYING_RACK.get()?null:(w,p,st,e)->HerbDryingRackEntity.tick(w,p,st,(HerbDryingRackEntity)e);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof HerbDryingRackEntity rack))return InteractionResult.PASS;
        if(!l.isClientSide){ItemStack held=player.getItemInHand(hand);
            if(rack.contents().isEmpty()&&rack.insert(held)){if(!player.getAbilities().instabuild)held.shrink(1);}
            else if(held.isEmpty()&&!rack.contents().isEmpty()){ItemStack taken=rack.take();if(!player.getInventory().add(taken))player.drop(taken,false);}
            else if(!rack.contents().isEmpty())player.displayClientMessage(Component.translatable("message.ourmagic.herb_drying_rack.status",rack.percent()),true);
            else player.displayClientMessage(Component.translatable("message.ourmagic.herb_drying_rack.hint"),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
        if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof HerbDryingRackEntity rack)Block.popResource(l,p,rack.take());
        super.onRemove(s,l,p,replacement,moving);
    }
}
