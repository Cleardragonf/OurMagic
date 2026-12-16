package com.ourmagic.magic;

import com.ourmagic.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import java.util.List;
import java.util.ArrayList;

public final class GrimoireRealms {
    private static final String TAG="OurMagicRealmAddresses";
    public static final int LIMIT=128;
    public static final String PORTAL_PREFIX="portal:";
    public static boolean isPortal(Entry entry){return entry.address().startsWith(PORTAL_PREFIX);}
    public static String portalAddress(net.minecraft.resources.ResourceLocation dimension,net.minecraft.core.BlockPos pos){
        return PORTAL_PREFIX+dimension+"@"+pos.getX()+","+pos.getY()+","+pos.getZ();
    }
    public static void recordPortal(net.minecraft.world.entity.player.Player player,net.minecraft.resources.ResourceLocation dimension,net.minecraft.core.BlockPos pos,boolean realm){
        ItemStack book=GrimoireKnowledge.researchBook(player);
        String address=realm?dimension.toString():portalAddress(dimension,pos);
        if(entries(book).stream().anyMatch(e->e.address().equals(address)))return;
        if(put(book,address,realm?"Realm "+dimension.getPath():"Portal "+pos.getX()+", "+pos.getY()+", "+pos.getZ())){
            player.getInventory().setChanged();
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Destination recorded in held grimoire."),false);
        }
    }
    private static final String SELECTED="OurMagicTravelTarget";
    public static String selected(ItemStack book){
        if(!book.is(ModItems.GRIMOIRE.get())||!book.hasTag())return "";
        String key=book.getTag().getString(SELECTED);
        return entries(book).stream().anyMatch(e->e.address().equals(key))?key:"";
    }
    public static boolean select(ItemStack book,String address){
        if(!book.is(ModItems.GRIMOIRE.get()))return false;
        if(address.isEmpty()){book.getOrCreateTag().remove(SELECTED);return true;}
        if(entries(book).stream().noneMatch(e->e.address().equals(address)))return false;
        book.getOrCreateTag().putString(SELECTED,address);return true;
    }
    public record PortalTarget(net.minecraft.resources.ResourceLocation dimension,net.minecraft.core.BlockPos position){}
    public static PortalTarget parsePortal(String address){
        if(!address.startsWith(PORTAL_PREFIX))return null;
        try{
            String[] parts=address.substring(PORTAL_PREFIX.length()).split("@",-1);
            if(parts.length!=2)return null;
            var dimension=net.minecraft.resources.ResourceLocation.tryParse(parts[0]);
            String[] coords=parts[1].split(",",-1);
            if(dimension==null||coords.length!=3)return null;
            return new PortalTarget(dimension,new net.minecraft.core.BlockPos(Integer.parseInt(coords[0]),Integer.parseInt(coords[1]),Integer.parseInt(coords[2])));
        }catch(IllegalArgumentException e){return null;}
    }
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
        data.remove(address);book.getTag().put(TAG,data);if(address.equals(book.getTag().getString(SELECTED)))book.getTag().remove(SELECTED);return true;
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
