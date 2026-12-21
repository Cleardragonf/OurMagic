package com.ourmagic.block;
import com.ourmagic.block.entity.CookingPotEntity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class CookingPotBlock extends Block implements EntityBlock {
    public CookingPotBlock(Properties p){super(p);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(2,0,2,14,10,14);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new CookingPotEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide||t!=ModBlockEntities.COOKING_POT.get()?null:(w,p,st,e)->CookingPotEntity.tick(w,p,st,(CookingPotEntity)e);}
    private static void give(Player p,ItemStack s){if(!s.isEmpty()&&!p.getInventory().add(s))p.drop(s,false);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof CookingPotEntity pot))return InteractionResult.PASS;
        if(!l.isClientSide){
            ItemStack held=player.getItemInHand(hand);
            if(held.is(Items.BOWL)&&pot.portions()>0){ItemStack meal=pot.serve();if(!player.getAbilities().instabuild)held.shrink(1);give(player,meal);}
            else if(held.isEmpty()&&player.isShiftKeyDown())give(player,pot.removeInput());
            else if(!held.isEmpty()&&!held.is(Items.BOWL)&&pot.insert(held)){if(!player.getAbilities().instabuild)held.shrink(1);}
            else player.displayClientMessage(Component.translatable("message.ourmagic.pot.status",pot.count(),pot.percent(),pot.portions()),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
        if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof CookingPotEntity pot){
            while(pot.count()>0)Block.popResource(l,p,pot.removeInput());
            // Unserved meals are lost on breaking; no free serving bowls.
        }
        super.onRemove(s,l,p,replacement,moving);
    }
}
