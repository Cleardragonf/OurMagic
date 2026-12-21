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
            if(held.is(com.ourmagic.registry.ModItems.WOODEN_SPOON.get())&&pan.flip()){
                player.displayClientMessage(Component.literal("Flipped the meal"),true);
            }else if(held.is(com.ourmagic.registry.ModItems.BUTTER.get())&&pan.baste()){
                if(!player.getAbilities().instabuild)held.shrink(1);
                player.displayClientMessage(Component.literal("Basted the meal"),true);
            }else if(pan.contents().isEmpty()&&!held.isEmpty()&&l.getRecipeManager().getRecipeFor(ModRecipeSerializers.FRYING_TYPE.get(),new SimpleContainer(held.copyWithCount(1)),l).isPresent()){
                pan.setContents(held.copyWithCount(1));pan.setChef(player.getUUID());if(!player.getAbilities().instabuild)held.shrink(1);
            }else if(held.isEmpty()&&!pan.contents().isEmpty()&&(pan.finished()||player.isShiftKeyDown())){
                ItemStack result=pan.contents().copy();pan.setContents(ItemStack.EMPTY);if(!player.getInventory().add(result))player.drop(result,false);
            }else player.displayClientMessage(Component.translatable("message.ourmagic.skillet.status",pan.progress()*100/160),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,net.minecraft.util.RandomSource random){
        if(level.getBlockEntity(pos) instanceof SkilletEntity pot && (!pot.contents().isEmpty() && !pot.finished()) && com.ourmagic.cooking.CookingHeat.isHeated(level,pos)){
            if(random.nextInt(3)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,pos.getX()+.35+random.nextDouble()*.3,pos.getY()+.65,pos.getZ()+.35+random.nextDouble()*.3,0,.025,0);
            if(random.nextInt(4)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,pos.getX()+.35+random.nextDouble()*.3,pos.getY()+.21,pos.getZ()+.35+random.nextDouble()*.3,0,.006,0);
            if(random.nextInt(30)==0)level.playLocalSound(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,net.minecraft.sounds.SoundEvents.FIRE_AMBIENT,net.minecraft.sounds.SoundSource.BLOCKS,.25F,1.2F,false);
        }
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
        if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof SkilletEntity pan){Block.popResource(l,p,pan.contents().copy());pan.setContents(ItemStack.EMPTY);}
        super.onRemove(s,l,p,replacement,moving);
    }
}

