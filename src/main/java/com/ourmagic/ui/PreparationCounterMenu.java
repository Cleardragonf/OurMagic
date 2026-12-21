package com.ourmagic.ui;

import com.ourmagic.block.entity.PreparationCounterEntity;
import com.ourmagic.recipe.ModRecipeSerializers;
import com.ourmagic.recipe.PreparationRecipe;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraft.network.FriendlyByteBuf;
import java.util.Optional;

/** Ingredient slots 0-8; preview-only output is crafted server-side via button 0. */
public final class PreparationCounterMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final BlockPos pos;
    private final IItemHandler ingredients;

    public PreparationCounterMenu(int id,Inventory inventory,FriendlyByteBuf buffer){
        this(id,inventory,buffer.readBlockPos(),null);
    }
    public PreparationCounterMenu(int id,Inventory inventory,PreparationCounterEntity counter){
        this(id,inventory,counter.getBlockPos(),counter.ingredients());
    }
    private PreparationCounterMenu(int id,Inventory inventory,BlockPos pos,IItemHandler handler){
        super(ModMenus.PREPARATION_COUNTER.get(),id);
        this.inventory=inventory;
        this.pos=pos.immutable();
        this.ingredients=handler==null?new net.minecraftforge.items.ItemStackHandler(9):handler;
        for(int i=0;i<9;i++) addSlot(new SlotItemHandler(ingredients,i,30+(i%3)*18,17+(i/3)*18));
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)
            addSlot(new Slot(inventory,col+row*9+9,8+col*18,84+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,142));
    }
    public ItemStack preview(){
        Optional<PreparationRecipe> r=findRecipe();
        return r.map(recipe->recipe.getResultItem(inventory.player.level().registryAccess())).orElse(ItemStack.EMPTY);
    }
    private Container input(){
        SimpleContainer c=new SimpleContainer(9);
        for(int i=0;i<9;i++)c.setItem(i,ingredients.getStackInSlot(i).copy());
        return c;
    }
    private Optional<PreparationRecipe> findRecipe(){
        return inventory.player.level().getRecipeManager().getRecipeFor(ModRecipeSerializers.PREPARATION_TYPE.get(),input(),inventory.player.level());
    }
    @Override public boolean clickMenuButton(Player player,int id){
        if(id!=0||player.level().isClientSide||!stillValid(player))return false;
        Optional<PreparationRecipe> found=findRecipe();
        if(found.isEmpty())return false;
        PreparationRecipe recipe=found.get();
        int[] slots=recipe.findMatchingSlots(input());
        if(slots==null)return false;
        ItemStack output=recipe.assemble(input(),player.level().registryAccess());
        if(output.isEmpty())return false;
        // Require complete inventory capacity before consuming anything.
        ItemStack remaining=output.copy();
        for(ItemStack dest:player.getInventory().items){
            if(remaining.isEmpty())break;
            if(!dest.isEmpty()&&ItemStack.isSameItemSameTags(dest,remaining)){
                remaining.shrink(Math.min(remaining.getCount(),dest.getMaxStackSize()-dest.getCount()));
            }
        }
        for(ItemStack dest:player.getInventory().items){
            if(remaining.isEmpty())break;
            if(dest.isEmpty())remaining.shrink(Math.min(remaining.getCount(),remaining.getMaxStackSize()));
        }
        if(!remaining.isEmpty())return false;
        for(int slot:slots) ingredients.extractItem(slot,1,false);
        player.getInventory().add(output);
        broadcastChanges();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);
        if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack original=slot.getItem();
        ItemStack copy=original.copy();
        if(index<9){
            if(!moveItemStackTo(original,9,45,true))return ItemStack.EMPTY;
        }else if(!moveItemStackTo(original,0,9,false))return ItemStack.EMPTY;
        if(original.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        return copy;
    }
    @Override public boolean stillValid(Player player){
        return player.level().getBlockState(pos).is(ModBlocks.PREPARATION_COUNTER.get()) &&
            player.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)<=64.0;
    }
}
