package com.ourmagic.magic.ritual;
import net.minecraft.world.item.ItemStack;

/** A legal single-item prototype plus an independent quantity. */
public final class OfferingSlot {
    public static final int LIMIT=16384;
    private ItemStack item=ItemStack.EMPTY;
    private int count;
    public int count(){return count;}
    public boolean isEmpty(){return count==0;}
    public ItemStack item(){return item.copy();}
    public boolean matches(ItemStack stack){return isEmpty()||ItemStack.isSameItemSameTags(item,stack);}
    public int deposit(ItemStack stack,int requested,int limit){
        if(stack.isEmpty()||!matches(stack)) return 0;
        int amount=Math.min(Math.min(requested,stack.getCount()),Math.max(0,limit-count));
        if(amount<=0)return 0;
        if(isEmpty()){item=stack.copy();item.setCount(1);}
        count+=amount;stack.shrink(amount);return amount;
    }
    public ItemStack portion(int requested){
        if(isEmpty())return ItemStack.EMPTY;
        ItemStack result=item.copy();result.setCount(Math.min(Math.min(requested,count),item.getMaxStackSize()));return result;
    }
    public void remove(int amount){count=Math.max(0,count-amount);if(count==0)item=ItemStack.EMPTY;}
    public void clear(){remove(count);}
    public void restore(ItemStack prototype,int quantity){
        clear();if(prototype.isEmpty()||quantity<=0)return;
        item=prototype.copy();item.setCount(1);count=Math.min(quantity,LIMIT);
    }
}
