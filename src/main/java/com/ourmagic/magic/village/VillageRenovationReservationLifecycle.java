package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Final reservation cleanup; invoke only after the coordinator confirms structural completion. */
public final class VillageRenovationReservationLifecycle {
    private VillageRenovationReservationLifecycle() {}

    public static boolean verifiedCompleted(ServerLevel level,ChunkPos settlement,BlockPos origin) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(settlement))return false;
        var renovation=data.renovation(settlement);
        if(renovation==null||renovation.upgrade().origin()!=origin.asLong()
                ||renovation.step()<VillageRenovationPlan.changes(renovation.upgrade()).size())return false;
        var journal=VillageResidentAssignments.get(level);
        var assignments=journal.forProject(settlement,origin);
        if(!data.renovationRosterKnown(settlement)||assignments.size()!=data.renovationResidents(settlement).size()
                ||assignments.stream().anyMatch(a->!java.util.Objects.equals(data.renovationResidents(settlement).get(a.resident()),a.originalHome().asLong())))return false;
        var reservations=VillageAccommodationReservations.get(level);
        // Empty journal cannot prove that a nonempty reservation set is safe to release.
        if(assignments.isEmpty())return reservations.reserved(settlement,origin).isEmpty();
        var site=VillageResidentRelocation.footprint(renovation.upgrade());
        for(var assignment:assignments) {
            if(assignment.stage()!=VillageResidentAssignments.Stage.RETURNED)return false;
            if(!(level.getEntity(assignment.resident()) instanceof Villager resident)||!resident.isAlive())return false;
            var destination=journal.destination(assignment.resident());
            if(destination.isEmpty())return false;
            BlockPos bed=destination.get();
            if(!level.hasChunkAt(bed)||!site.intersects(new net.minecraft.world.phys.AABB(bed)))return false;
            var state=level.getBlockState(bed);
            if(!(state.getBlock() instanceof BedBlock)||state.getValue(BedBlock.PART)!=BedPart.HEAD)return false;
            var home=resident.getBrain().getMemory(MemoryModuleType.HOME);
            if(home.isEmpty()||!home.get().dimension().equals(level.dimension())
                    ||!home.get().pos().equals(bed))return false;
            if(!level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),bed,1,PoiManager.Occupancy.IS_OCCUPIED)
                    .anyMatch(p->p.getPos().equals(bed)))return false;
        }
        return true;
    }

    /** Called after the property registry is committed; independent level reconciliation retries leftovers. */
    public static void cleanupFinished(ServerLevel level,ChunkPos settlement,BlockPos origin) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(settlement)||!data.residences(settlement).containsKey(origin.asLong()))return;
        var active=data.renovation(settlement);
        if(active!=null&&active.upgrade().origin()==origin.asLong())return;
        var journal=VillageResidentAssignments.get(level);
        var assignments=journal.forProject(settlement,origin);
        if(assignments.stream().anyMatch(a->a.stage()!=VillageResidentAssignments.Stage.RETURNED))return;
        for(var assignment:assignments)journal.releaseReturned(assignment.resident());
        VillageAccommodationReservations.get(level).release(settlement,origin);
    }
}
