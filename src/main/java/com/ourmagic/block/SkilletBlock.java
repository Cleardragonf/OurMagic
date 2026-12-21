package com.ourmagic.block;
import com.ourmagic.block.entity.SkilletEntity;
import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.recipe.ModRecipeSerializers;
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
public final class SkilletBlock extends Block implements EntityBlock {
    public SkilletBlock(Properties p){super(p);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.or(Block.box(2,0,2,14,3,14),Block.box(7,1,0,9,3,2));}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new SkilletEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide||t!=ModBlockEntities.SKILLET.get()?null:(w,p,st,e)->SkilletEntity.tick(w,p,st,(SkilletEntity)e);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof SkilletEntity pan))return InteractionResult.PASS;
        if(!l.isClientSide){
            ItemStack held=player.getItemInHand(hand);
            if(pan.contents().isEmpty()&&!held.isEmpty()&&l.getRecipeManager().getRecipeFor(ModRecipeSerializers.FRYING_TYPE.get(),new SimpleContainer(held.copyWithCount(1)),l).isPresent()){
                pan.setContents(held.copyWithCount(1));if(!player.getAbilities().instabuild)held.shrink(1);
            }else if(held.isEmpty()&&!pan.contents().isEmpty()&&(pan.finished()||player.isShiftKeyDown())){
                ItemStack result=pan.contents().copy();pan.setContents(ItemStack.EMPTY);if(!player.getInventory().add(result))player.drop(result,false);
            }else player.displayClientMessage(Component.translatable("message.ourmagic.skillet.status",pan.progress()*100/160),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
        if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof SkilletEntity pan){Block.popResource(l,p,pan.contents().copy());pan.setContents(ItemStack.EMPTY);}
        super.onRemove(s,l,p,replacement,moving);
    }
}
