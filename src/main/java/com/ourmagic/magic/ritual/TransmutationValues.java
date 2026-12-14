package com.ourmagic.magic.ritual;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Conservative starter values. No arbitrary items, NBT, or fractional output. */
public final class TransmutationValues {
    private static final Map<Item,Integer> VALUES=Map.of(
            Items.COPPER_INGOT,16, Items.IRON_INGOT,32, Items.GOLD_INGOT,64,
            Items.DIAMOND,512, Items.EMERALD,256, Items.AMETHYST_SHARD,16);
    private TransmutationValues() {}
    public record Exchange(ItemStack output,int extraMana) {}
    public static Optional<Exchange> plan(List<ItemStack> offerings) {
        if(offerings.size()<2) return Optional.empty();
        ItemStack sample=offerings.get(0);
        if(sample.isEmpty() || sample.getCount()!=1 || sample.hasTag()) return Optional.empty();
        Integer unit=VALUES.get(sample.getItem());
        if(unit==null) return Optional.empty();
        long total=0;
        for(int i=1;i<offerings.size();i++) {
            ItemStack stack=offerings.get(i);
            if(stack.isEmpty()) continue;
            Integer value=VALUES.get(stack.getItem());
            if(value==null || stack.hasTag() || stack.is(sample.getItem())) return Optional.empty();
            total+=(long)value*stack.getCount();
        }
        if(total==0 || total%unit!=0 || total/unit>sample.getMaxStackSize()) return Optional.empty();
        return Optional.of(new Exchange(new ItemStack(sample.getItem(),(int)(total/unit)),(int)((total+63)/64)));
    }
}
