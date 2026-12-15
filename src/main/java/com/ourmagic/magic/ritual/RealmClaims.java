package com.ourmagic.magic.ritual;

import com.ourmagic.OurMagic;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Permanent server-wide assignments of pre-registered independent dimensions. */
public final class RealmClaims extends SavedData {
    public static final int MAX_REALMS=8;
    private final Map<UUID,Integer> owners=new HashMap<>();
    public static RealmClaims get(MinecraftServer server){
        return server.overworld().getDataStorage().computeIfAbsent(RealmClaims::load,RealmClaims::new,OurMagic.MOD_ID+"_realm_claims");
    }
    public static ResourceKey<Level> key(int slot){
        return ResourceKey.create(Registries.DIMENSION,new ResourceLocation(OurMagic.MOD_ID,"personal_realm_"+(slot+1)));
    }
    public static boolean isPersonal(ResourceKey<Level> dimension){
        for(int i=0;i<MAX_REALMS;i++)if(key(i).equals(dimension))return true;
        return false;
    }
    public int slot(UUID owner){return owners.getOrDefault(owner,-1);}
    public int availableSlot(){
        for(int i=0;i<MAX_REALMS;i++)if(!owners.containsValue(i))return i;
        return -1;
    }
    public boolean claim(UUID owner,ResourceKey<Level> dimension){
        int existing=slot(owner);
        if(existing>=0)return key(existing).equals(dimension);
        for(int i=0;i<MAX_REALMS;i++)if(key(i).equals(dimension)&&!owners.containsValue(i)){
            owners.put(owner,i);setDirty();return true;
        }
        return false;
    }
    public static RealmClaims load(CompoundTag tag){
        RealmClaims data=new RealmClaims();
        ListTag list=tag.getList("Claims",10);
        for(int i=0;i<list.size();i++){
            CompoundTag entry=list.getCompound(i);
            int slot=entry.getInt("Slot");
            if(entry.hasUUID("Owner")&&slot>=0&&slot<MAX_REALMS&&!data.owners.containsValue(slot))
                data.owners.putIfAbsent(entry.getUUID("Owner"),slot);
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag){
        ListTag list=new ListTag();
        for(var entry:owners.entrySet()){
            CompoundTag value=new CompoundTag();
            value.putUUID("Owner",entry.getKey());value.putInt("Slot",entry.getValue());list.add(value);
        }
        tag.put("Claims",list);return tag;
    }
}
