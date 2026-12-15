package com.ourmagic.magic.ritual;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Conservative starter values. No arbitrary items or NBT. Fractional output is rounded down. */
public final class TransmutationValues {
    private static final Map<Item,Integer> VALUES=Map.of(
            Items.COPPER_INGOT,16, Items.IRON_INGOT,32, Items.GOLD_INGOT,64,
            Items.DIAMOND,512, Items.EMERALD,256, Items.AMETHYST_SHARD,16,
            Items.IRON_BLOCK,288, Items.GOLD_BLOCK,576, Items.COPPER_BLOCK,144,
            Items.DIAMOND_BLOCK,4608);
    private TransmutationValues() {}
    public record Exchange(Item item,int unit,long totalValue,int extraMana) {
        public int count(){return (int)(totalValue/unit);}
        public int fundedCount(int energy){return (int)Math.min(16384L,Math.min(totalValue,64L*Math.max(0,energy))/unit);}
        public List<ItemStack> outputs(int count) {
            java.util.ArrayList<ItemStack> outputs=new java.util.ArrayList<>();
            for(int left=count;left>0;) {
                int amount=Math.min(left,new ItemStack(item).getMaxStackSize());
                outputs.add(new ItemStack(item,amount));
                left-=amount;
            }
            return List.copyOf(outputs);
        }
    }
    public static Optional<Exchange> plan(List<OfferingSlot> offerings) {
        if(offerings.size()<2) return Optional.empty();
        ItemStack sample=offerings.get(0).portion(2);
        if(sample.isEmpty() || sample.getCount()!=1 || sample.hasTag()) return Optional.empty();
        Integer unit=VALUES.get(sample.getItem());
        if(unit==null) return Optional.empty();
        long total=0;
        for(int i=1;i<offerings.size();i++) {
            ItemStack stack=offerings.get(i).item();
            if(stack.isEmpty()) continue;
            Integer value=VALUES.get(stack.getItem());
            if(value==null || stack.hasTag() || stack.is(sample.getItem())) return Optional.empty();
            total+=(long)value*offerings.get(i).count();
        }
        if(total<unit) return Optional.empty();
        return Optional.of(new Exchange(sample.getItem(),unit,total,(int)((total+63)/64)));
    }
}
