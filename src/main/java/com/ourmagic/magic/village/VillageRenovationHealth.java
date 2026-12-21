package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent diagnostic checkpoint, not an authority to mutate blocks or HOME tickets. */
public final class VillageRenovationHealth extends SavedData {
    public enum Status { WAITING_FOR_BUILDER, WAITING_FOR_SUPPLIES, SITE_UNLOADED, DANGER,
        PROJECT_CONFLICT, NAVIGATION_BLOCKED, WAITING, RELOCATING, BUILDING, INSPECTION, COMPLETED, CANCELLED }
    public record Snapshot(long origin,int step,int residentsFingerprint,long lastProgress,long lastAttempt,Status status) {
        public boolean stalled(long now) {
            return status!=Status.COMPLETED&&status!=Status.CANCELLED&&now>=lastProgress&&now-lastProgress>=2400;
        }
    }
    private final Map<Long,Snapshot> projects=new HashMap<>();
    public static VillageRenovationHealth get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageRenovationHealth::load,VillageRenovationHealth::new,
            "ourmagic_renovation_health");
    }
    public Optional<Snapshot> snapshot(ChunkPos start) {
        return Optional.ofNullable(projects.get(start.toLong()));
    }
    public void observe(ChunkPos start,long origin,int step,int residentFingerprint,long now,Status status) {
        var old=projects.get(start.toLong());
        boolean progress=old==null||old.origin()!=origin||old.step()!=step
            ||old.residentsFingerprint()!=residentFingerprint||now<old.lastProgress()
            ||old.status()==Status.COMPLETED||old.status()==Status.CANCELLED;
        if(old!=null&&!progress&&old.status()==status&&now>=old.lastAttempt()&&now-old.lastAttempt()<200)return;
        projects.put(start.toLong(),new Snapshot(origin,step,residentFingerprint,
            progress?now:old.lastProgress(),now,status));setDirty();
    }
    /** Long-running blocked projects keep retrying; no elapsed-time cancellation or demolition. */
    public int retryDelay(ChunkPos start,long origin,long now) {
        var old=projects.get(start.toLong());
        if(old==null||old.origin()!=origin||now<old.lastProgress())return 40;
        if(old.status()==Status.BUILDING||old.status()==Status.RELOCATING||old.status()==Status.INSPECTION)return 40;
        long age=now-old.lastProgress();
        return age>=6000?200:age>=1200?100:40;
    }
    private static VillageRenovationHealth load(CompoundTag tag) {
        var data=new VillageRenovationHealth();
        for(Tag raw:tag.getList("Projects",Tag.TAG_COMPOUND)) {
            var e=(CompoundTag)raw;
            try {
                data.projects.put(e.getLong("Settlement"),new Snapshot(e.getLong("Origin"),e.getInt("Step"),
                    e.getInt("ResidentsFingerprint"),e.getLong("LastProgress"),e.getLong("LastAttempt"),
                    Status.valueOf(e.getString("Status"))));
            } catch(IllegalArgumentException ignored) {}
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var list=new ListTag();
        projects.forEach((key,s)->{
            var e=new CompoundTag();e.putLong("Settlement",key);e.putLong("Origin",s.origin());
            e.putInt("Step",s.step());e.putInt("ResidentsFingerprint",s.residentsFingerprint());
            e.putLong("LastProgress",s.lastProgress());e.putLong("LastAttempt",s.lastAttempt());e.putString("Status",s.status().name());
            list.add(e);
        });tag.put("Projects",list);return tag;
    }
}
