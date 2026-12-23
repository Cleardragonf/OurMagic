package com.ourmagic.block;
import com.ourmagic.block.entity.CulinaryProcessorEntity;
import com.ourmagic.recipe.CulinaryProcessingRecipe.Station;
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

public final class CulinaryProcessorBlock extends Block implements EntityBlock {
    private final Station station;
    public CulinaryProcessorBlock(Properties p,Station station){super(p);this.station=station;}
    public Station station(){return station;}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return switch(station){case MILL->Block.box(1,0,1,15,13,15);case MORTAR->Block.box(3,0,3,13,7,13);case MIXER->Block.box(2,0,2,14,8,14);case CROCK->Block.box(2,0,2,14,15,14);};}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new CulinaryProcessorEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide||t!=ModBlockEntities.CULINARY_PROCESSOR.get()?null:(w,p,st,e)->CulinaryProcessorEntity.tick(w,p,st,(CulinaryProcessorEntity)e);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof CulinaryProcessorEntity e))return InteractionResult.PASS;
        if(!l.isClientSide){
            ItemStack held=player.getItemInHand(hand);
            if(held.isEmpty()&&(e.ready()||player.isShiftKeyDown())){ItemStack result=e.collect(!e.ready());if(!result.isEmpty()&&!player.getInventory().add(result))player.drop(result,false);}
            else if(held.isEmpty()&&e.start(player.getUUID())){l.playSound(null,p,net.minecraft.sounds.SoundEvents.WOOD_HIT,net.minecraft.sounds.SoundSource.BLOCKS,.6F,1.2F);player.displayClientMessage(Component.translatable("message.ourmagic.processor.started"),true);}
            else if(!held.isEmpty()&&e.insert(held)){if(!player.getAbilities().instabuild)held.shrink(1);if(e.start(player.getUUID())){l.playSound(null,p,net.minecraft.sounds.SoundEvents.WOOD_HIT,net.minecraft.sounds.SoundSource.BLOCKS,.6F,1.2F);player.displayClientMessage(Component.translatable("message.ourmagic.processor.started"),true);}else player.displayClientMessage(Component.translatable("message.ourmagic.processor.inputs",e.inputCount()),true);}
            else player.displayClientMessage(Component.translatable(e.busy()?"message.ourmagic.processor.progress":"message.ourmagic.processor.hint",e.percent()),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof CulinaryProcessorEntity e)e.dropContents();super.onRemove(s,l,p,next,moving);}
}
