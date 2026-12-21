package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;

/** Exclusive reservations between village projects; vanilla HOME claims remain authoritative. */
public final class VillageAccommodationReservations extends SavedData {
    private record Owner(long settlement,long origin) {}
    private final Map<Long,Owner> beds=new HashMap<>();
    public static VillageAccommodationReservations get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageAccommodationReservations::load,
            VillageAccommodationReservations::new,"ourmagic_accommodation_reservations");
    }
    public boolean reserve(ServerLevel level,ChunkPos start,BlockPos origin,List<BlockPos> candidates,int count) {
        if(count<0||count>64)return false;
        Owner owner=new Owner(start.toLong(),origin.asLong());
        List<BlockPos> selected=candidates.stream().distinct()
            .filter(p->level.hasChunkAt(p)&&level.getWorldBorder().isWithinBounds(p))
            .filter(p->!beds.containsKey(p.asLong())||owner.equals(beds.get(p.asLong())))
            .filter(p->level.getPoiManager().exists(p,h->h.is(PoiTypes.HOME)))
            .filter(p->level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),p,1,
                PoiManager.Occupancy.HAS_SPACE).anyMatch(r->r.getPos().equals(p)))
            .limit(count).toList();
        if(selected.size()!=count)return false;
        beds.entrySet().removeIf(e->e.getValue().equals(owner));
        for(BlockPos p:selected)beds.put(p.asLong(),owner);
        setDirty();return true;
    }
    public boolean reserveAdditional(ServerLevel level,ChunkPos start,BlockPos origin,BlockPos bed) {
        Owner owner=new Owner(start.toLong(),origin.asLong());
        if(beds.containsKey(bed.asLong()))return owner.equals(beds.get(bed.asLong()));
        if(!level.hasChunkAt(bed)||!level.getWorldBorder().isWithinBounds(bed)
                ||!level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),bed,1,
                    PoiManager.Occupancy.HAS_SPACE).anyMatch(p->p.getPos().equals(bed)))return false;
        beds.put(bed.asLong(),owner);setDirty();return true;
    }
    /** Reconcile a bed already claimed by the exact resident, verified by the caller. */
    public boolean adopt(ChunkPos start,BlockPos origin,BlockPos bed) {
        Owner owner=new Owner(start.toLong(),origin.asLong());
        Owner previous=beds.putIfAbsent(bed.asLong(),owner);
        if(previous==null)setDirty();
        return previous==null||previous.equals(owner);
    }
    public boolean available(BlockPos bed) { return !beds.containsKey(bed.asLong()); }
    public void releaseBed(ChunkPos start,BlockPos origin,BlockPos bed) {
        if(beds.remove(bed.asLong(),new Owner(start.toLong(),origin.asLong())))setDirty();
    }
    public record Project(long settlement,long origin) {}
    public List<Project> projects() {
        return beds.values().stream().map(o->new Project(o.settlement(),o.origin())).distinct().toList();
    }
    public List<BlockPos> reserved(ChunkPos start,BlockPos origin) {
        Owner owner=new Owner(start.toLong(),origin.asLong());
        return beds.entrySet().stream().filter(e->e.getValue().equals(owner))
            .map(e->BlockPos.of(e.getKey())).toList();
    }
    public void release(ChunkPos start,BlockPos origin) {
        Owner owner=new Owner(start.toLong(),origin.asLong());
        if(beds.entrySet().removeIf(e->e.getValue().equals(owner)))setDirty();
    }
    public static VillageAccommodationReservations load(CompoundTag tag) {
        var data=new VillageAccommodationReservations();
        ListTag entries=tag.getList("Beds",Tag.TAG_COMPOUND);
        for(int i=0;i<entries.size();i++) {
            CompoundTag entry=entries.getCompound(i);
            data.beds.put(entry.getLong("Pos"),new Owner(entry.getLong("Settlement"),entry.getLong("Origin")));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag entries=new ListTag();
        beds.forEach((pos,owner)->{
            CompoundTag entry=new CompoundTag();
            entry.putLong("Pos",pos);entry.putLong("Settlement",owner.settlement());
            entry.putLong("Origin",owner.origin());entries.add(entry);
        });
        tag.put("Beds",entries);return tag;
    }
}
