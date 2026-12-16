package com.ourmagic.magic;

import com.ourmagic.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import java.util.List;
import java.util.ArrayList;

public final class GrimoireRealms {
    private static final String TAG="OurMagicRealmAddresses";
    public static final int LIMIT=128;
    private GrimoireRealms(){}
    public record Entry(String address,String name){}
    public static List<Entry> entries(ItemStack book){
        if(!book.hasTag())return List.of();
        CompoundTag data=book.getTag().getCompound(TAG);
        var result=new ArrayList<Entry>();
        for(String address:new java.util.TreeSet<>(data.getAllKeys()))
            result.add(new Entry(address,data.getString(address)));
        return List.copyOf(result);
    }
    public static boolean put(ItemStack book,String address,String name){
        if(!book.is(ModItems.GRIMOIRE.get())||address.isBlank()||address.length()>128||name.length()>64
            ||address.chars().anyMatch(Character::isISOControl)||name.chars().anyMatch(Character::isISOControl))return false;
        var root=book.getOrCreateTag();var data=root.getCompound(TAG);
        if(!data.contains(address)&&data.size()>=LIMIT)return false;
        data.putString(address,name.isBlank()?address:name);
        root.put(TAG,data);return true;
    }
    public static boolean remove(ItemStack book,String address){
        if(!book.is(ModItems.GRIMOIRE.get())||!book.hasTag())return false;
        var data=book.getTag().getCompound(TAG);
        if(!data.contains(address))return false;
        data.remove(address);book.getTag().put(TAG,data);return true;
    }
    public static int copy(ItemStack source,ItemStack destination){
        if(source==destination||!source.is(ModItems.GRIMOIRE.get()))return 0;
        int count=0;
        var existing=entries(destination);
        for(var entry:entries(source))
            if(existing.stream().noneMatch(e->e.address().equals(entry.address()))&&put(destination,entry.address(),entry.name()))count++;
        return count;
    }
}
