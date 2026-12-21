package com.ourmagic.block;

import com.ourmagic.block.entity.PreparationCounterEntity;
import com.ourmagic.ui.PreparationCounterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public final class PreparationCounterBlock extends Block implements EntityBlock {
    public PreparationCounterBlock(Properties properties){super(properties);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PreparationCounterEntity(pos,state);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(player.isShiftKeyDown() && !player.getItemInHand(hand).isEmpty()
            && com.ourmagic.cooking.PreparationIngredients.technique(player.getItemInHand(hand)) != null){
            if(!level.isClientSide){
                net.minecraft.world.item.ItemStack stack=player.getItemInHand(hand);
                net.minecraft.nbt.CompoundTag tag=stack.getOrCreateTag();
                com.ourmagic.cooking.PreparationTechnique technique=
                    com.ourmagic.cooking.PreparationIngredients.technique(stack);
                if(!tag.getBoolean("OurMagicPrepared")){
                    int required=com.ourmagic.cooking.PreparationMastery.requiredActions(player,technique);
                    int progress=Math.min(required,technique.advance(tag.getInt("OurMagicPreparationProgress")));
                    tag.putInt("OurMagicPreparationProgress",progress);
                    if(progress>=required){
                        com.ourmagic.cooking.PreparationMastery.complete(player,technique);
                        tag.putBoolean("OurMagicPrepared",true);
                        tag.putString("OurMagicPreparationTechnique",technique.name());
                        tag.remove("OurMagicPreparationProgress");
                    }
                    player.displayClientMessage(Component.literal(technique.label()+": "+progress+"/"+required),true);
                }else player.displayClientMessage(Component.literal("Ingredient already prepared."),true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof PreparationCounterEntity counter && player instanceof net.minecraft.server.level.ServerPlayer server){
            NetworkHooks.openScreen(server,new SimpleMenuProvider((id,inv,p)->new PreparationCounterMenu(id,inv,counter),Component.translatable("container.ourmagic.preparation_counter")),pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof PreparationCounterEntity counter)
            counter.dropContents();
        super.onRemove(state,level,pos,next,moving);
    }
}
