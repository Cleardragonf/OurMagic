package com.ourmagic.cooking;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;

/** Single authoritative ledger shared by every dimension. Server thread only. */
public final class CulinarySavedData extends SavedData {
    private final CompoundTag chefs;
    public CulinarySavedData(){this(new CompoundTag());}
    private CulinarySavedData(CompoundTag chefs){this.chefs=chefs;}
    public static CulinarySavedData load(CompoundTag tag){return new CulinarySavedData(tag.getCompound("Chefs"));}
    public static CulinarySavedData get(MinecraftServer server){
        return server.overworld().getDataStorage().computeIfAbsent(CulinarySavedData::load,CulinarySavedData::new,"ourmagic_culinary_mastery");
    }
    public boolean contains(UUID chef){return chefs.contains(chef.toString(),10);}
    public CompoundTag read(UUID chef){return chefs.getCompound(chef.toString()).copy();}
    public void write(UUID chef,CompoundTag data){chefs.put(chef.toString(),data.copy());setDirty();}
    @Override public CompoundTag save(CompoundTag tag){tag.put("Chefs",chefs.copy());return tag;}
}
