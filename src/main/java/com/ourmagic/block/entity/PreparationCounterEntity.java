package com.ourmagic.block.entity;

import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/** Persistent ingredients; counter contents remain after GUI closes and world reloads. */
public final class PreparationCounterEntity extends BlockEntity {
    private final ItemStackHandler ingredients = new ItemStackHandler(9) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    public PreparationCounterEntity(BlockPos pos,BlockState state){super(ModBlockEntities.PREPARATION_COUNTER.get(),pos,state);}
    public ItemStackHandler ingredients(){return ingredients;}
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.put("Ingredients",ingredients.serializeNBT());
    }
    @Override public void load(CompoundTag tag){
        super.load(tag);
        if(tag.contains("Ingredients",10))ingredients.deserializeNBT(tag.getCompound("Ingredients"));
    }
    public void dropContents(){
        if(level==null||level.isClientSide)return;
        for(int i=0;i<9;i++){
            ItemStack item=ingredients.extractItem(i,64,false);
            if(!item.isEmpty())net.minecraft.world.level.block.Block.popResource(level,worldPosition,item);
        }
    }
}
