package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/** Dimension-local relocation journal. Does not itself mutate vanilla POI ownership. */
public final class VillageResidentAssignments extends SavedData {
    public enum Stage { RESERVED, RELOCATING, CLEARED, RETURNING, RETURNED }
    public record Assignment(long settlement, BlockPos origin, UUID resident,
                             BlockPos originalHome, BlockPos temporaryHome, Stage stage) {}
    private final Map<UUID,Assignment> assignments = new HashMap<>();
    private final Map<UUID,BlockPos> destinations = new HashMap<>();
    private final Set<UUID> confirmedDead=new HashSet<>();
    private record Project(long settlement,BlockPos origin) {}
    private final Map<Project,Set<UUID>> byProject=new HashMap<>();
    private final Map<BlockPos,Integer> bedUse=new HashMap<>();
    private void addBed(BlockPos bed) {bedUse.merge(bed,1,Integer::sum);}
    private void removeBed(BlockPos bed) {if(bed!=null)bedUse.computeIfPresent(bed,(p,n)->n<=1?null:n-1);}
    public boolean isBedAssigned(BlockPos bed) {return bedUse.containsKey(bed);}
    private void index(Assignment a) {
        byProject.computeIfAbsent(new Project(a.settlement(),a.origin()),k->new HashSet<>()).add(a.resident());addBed(a.temporaryHome());
    }
    private void removeAssignment(UUID resident) {
        var a=assignments.remove(resident);
        if(a!=null) {
            var key=new Project(a.settlement(),a.origin());
            byProject.computeIfPresent(key,(k,ids)->{ids.remove(resident);return ids.isEmpty()?null:ids;});
            removeBed(a.temporaryHome());
        }
        removeBed(destinations.remove(resident));confirmedDead.remove(resident);
    }

    public static VillageResidentAssignments get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageResidentAssignments::load,
            VillageResidentAssignments::new,"ourmagic_resident_assignments");
    }

    public boolean assign(ChunkPos settlement, BlockPos origin, UUID resident,
                          BlockPos originalHome, BlockPos temporaryHome) {
        if(originalHome.equals(temporaryHome)) return false;
        Assignment existing=assignments.get(resident);
        if(existing!=null) return existing.settlement()==settlement.toLong()
            && existing.origin().equals(origin) && existing.originalHome().equals(originalHome)
            && existing.temporaryHome().equals(temporaryHome);
        if(isBedAssigned(temporaryHome))return false;
        var assignment=new Assignment(settlement.toLong(),origin.immutable(),resident,
            originalHome.immutable(),temporaryHome.immutable(),Stage.RESERVED);
        assignments.put(resident,assignment);index(assignment);
        setDirty();
        return true;
    }

    public List<Assignment> forProject(ChunkPos settlement,BlockPos origin) {
        return byProject.getOrDefault(new Project(settlement.toLong(),origin),Set.of()).stream()
            .sorted().map(assignments::get).filter(Objects::nonNull).toList();
    }

    public Optional<Assignment> forResident(UUID resident) {
        return Optional.ofNullable(assignments.get(resident));
    }

    public List<Assignment> all() { return List.copyOf(assignments.values()); }
    public void markDead(UUID resident) {
        if(assignments.containsKey(resident)&&confirmedDead.add(resident))setDirty();
    }
    public boolean isConfirmedDead(UUID resident) { return confirmedDead.contains(resident); }
    public void clearDeath(UUID resident) { if(confirmedDead.remove(resident))setDirty(); }
    /** Death is confirmed by a server death event, never by an absent/unloaded entity. */
    public boolean removeDead(UUID resident) {
        if(!confirmedDead.remove(resident))return false;
        removeAssignment(resident);setDirty();return true;
    }
    public boolean replaceTemporary(UUID resident,BlockPos replacement,Stage next) {
        Assignment a=assignments.get(resident);
        if(a==null||replacement.equals(a.originalHome())||replacement.equals(a.temporaryHome())
                ||(next!=Stage.RESERVED&&next!=Stage.RELOCATING)
                ||isBedAssigned(replacement))return false;
        assignments.put(resident,new Assignment(a.settlement(),a.origin(),resident,a.originalHome(),
            replacement.immutable(),next));
        removeBed(a.temporaryHome());addBed(replacement);removeBed(destinations.remove(resident));setDirty();return true;
    }
    public boolean clearUnclaimedDestination(UUID resident) {
        Assignment a=assignments.get(resident);
        if(a==null||a.stage()!=Stage.CLEARED)return false;
        BlockPos removed=destinations.remove(resident);
        if(removed!=null){removeBed(removed);setDirty();}
        return true;
    }
    public boolean discardReserved(UUID resident) {
        Assignment a=assignments.get(resident);
        if(a==null||a.stage()!=Stage.RESERVED)return false;
        removeAssignment(resident);setDirty();return true;
    }

    /** Persist a stable return destination before attempting a vanilla HOME transfer. */
    public boolean reserveDestination(UUID resident,BlockPos destination) {
        Assignment a=assignments.get(resident);
        if(a==null || a.stage()!=Stage.CLEARED || destination.equals(a.temporaryHome()))return false;
        BlockPos existing=destinations.get(resident);
        if(existing!=null)return existing.equals(destination);
        if(isBedAssigned(destination))return false;
        destinations.put(resident,destination.immutable());addBed(destination);
        setDirty();
        return true;
    }

    /** Retarget an uncompleted return. Caller verifies reachability and manages exact vanilla tickets. */
    public boolean retargetDestination(UUID resident,BlockPos expected,BlockPos replacement) {
        Assignment a=assignments.get(resident);
        if(a==null||(a.stage()!=Stage.CLEARED&&a.stage()!=Stage.RETURNING)
                ||!expected.equals(destinations.get(resident))||isBedAssigned(replacement))return false;
        destinations.put(resident,replacement.immutable());removeBed(expected);addBed(replacement);setDirty();return true;
    }
    public Optional<BlockPos> destination(UUID resident) {
        return Optional.ofNullable(destinations.get(resident));
    }

    public boolean advance(UUID resident,Stage expected,Stage next) {
        Assignment a=assignments.get(resident);
        if(a==null || a.stage()!=expected || next.ordinal()!=expected.ordinal()+1)return false;
        assignments.put(resident,new Assignment(a.settlement(),a.origin(),resident,
            a.originalHome(),a.temporaryHome(),next));
        setDirty();
        return true;
    }

    /** Caller must verify successful return and reconcile POI ownership first. */
    public boolean releaseReturned(UUID resident) {
        Assignment a=assignments.get(resident);
        if(a==null || a.stage()!=Stage.RETURNED)return false;
        removeAssignment(resident);
        setDirty();
        return true;
    }

    public static VillageResidentAssignments load(CompoundTag tag) {
        var data=new VillageResidentAssignments();
        ListTag entries=tag.getList("Residents",Tag.TAG_COMPOUND);
        for(int i=0;i<entries.size();i++) {
            CompoundTag e=entries.getCompound(i);
            if(!e.hasUUID("Resident") || !e.contains("Settlement",Tag.TAG_LONG)
                    || !e.contains("Origin",Tag.TAG_LONG) || !e.contains("Original",Tag.TAG_LONG)
                    || !e.contains("Temporary",Tag.TAG_LONG))continue;
            Stage stage;
            try { stage=Stage.valueOf(e.getString("Stage")); }
            catch(IllegalArgumentException ex) { stage=Stage.RESERVED; }
            UUID resident=e.getUUID("Resident");
            if(e.getBoolean("ConfirmedDead"))data.confirmedDead.add(resident);
            var a=new Assignment(e.getLong("Settlement"),BlockPos.of(e.getLong("Origin")),resident,
                BlockPos.of(e.getLong("Original")),BlockPos.of(e.getLong("Temporary")),stage);
            if(data.assignments.putIfAbsent(resident,a)==null)data.index(a);
        }
        for(int i=0;i<entries.size();i++) {
            CompoundTag e=entries.getCompound(i);
            if(!e.hasUUID("Resident")||!e.contains("Destination",Tag.TAG_LONG))continue;
            UUID id=e.getUUID("Resident");
            BlockPos destination=BlockPos.of(e.getLong("Destination"));
            if(data.assignments.containsKey(id)&&!data.isBedAssigned(destination)
                    &&data.destinations.putIfAbsent(id,destination)==null)data.addBed(destination);
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        ListTag entries=new ListTag();
        assignments.values().stream().sorted(Comparator.comparing(Assignment::resident)).forEach(a->{
            CompoundTag e=new CompoundTag();
            e.putUUID("Resident",a.resident());
            e.putLong("Settlement",a.settlement());
            e.putLong("Origin",a.origin().asLong());
            e.putLong("Original",a.originalHome().asLong());
            e.putLong("Temporary",a.temporaryHome().asLong());
            e.putString("Stage",a.stage().name());
            if(confirmedDead.contains(a.resident()))e.putBoolean("ConfirmedDead",true);
            if(destinations.containsKey(a.resident()))e.putLong("Destination",destinations.get(a.resident()).asLong());
            entries.add(e);
        });
        tag.put("Residents",entries);
        return tag;
    }
}
