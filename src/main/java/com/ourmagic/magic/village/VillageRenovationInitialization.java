package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;

/** Server-thread preparation only; never removes blocks or transfers HOME tickets. */
public final class VillageRenovationInitialization {
    private VillageRenovationInitialization() {}
    public enum Result { NO_DEMAND, BUSY, UNSAFE, NEEDS_MATERIALS, NEEDS_ACCOMMODATION, CONFLICT, PREPARED }

    public static Result prepare(ServerLevel level,ChunkPos start) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start)||data.housingShortage(start)==0)return Result.NO_DEMAND;
        if(data.activeBuild(start)!=null||data.renovation(start)!=null)return Result.BUSY;
        var candidate=data.preferredHousingUpgrade(start);
        if(candidate.isEmpty())return Result.UNSAFE;
        var upgrade=candidate.get();
        BlockPos origin=BlockPos.of(upgrade.origin());
        if(!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                ||level.getRaidAt(origin)!=null||!VillageRenovationPlan.ownedPreflight(level,start,upgrade))
            return Result.UNSAFE;
        var cost=VillageRenovationMaterials.budget(upgrade).required();
        if(data.stock(start,VillageDevelopmentData.Resource.WOOD)<cost.wood()
                ||data.stock(start,VillageDevelopmentData.Resource.STONE)<cost.stone())return Result.NEEDS_MATERIALS;
        var site=VillageResidentRelocation.footprint(upgrade);
        if(VillageRenovationRecovery.conflictingSite(data,start,site))return Result.CONFLICT;
        int width=Math.max(VillageConstructionTemplates.width(upgrade.existing()),VillageConstructionTemplates.width(upgrade.target()));
        int height=Math.max(VillageConstructionTemplates.height(upgrade.existing()),VillageConstructionTemplates.height(upgrade.target()));
        for(int x=0;x<width;x++)for(int z=0;z<width;z++)for(int y=0;y<=height;y++) {
            BlockPos p=origin.offset(x,y,z);
            if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p))
                return Result.UNSAFE;
        }
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        if(!journal.forProject(start,origin).isEmpty()||!reservations.reserved(start,origin).isEmpty())
            return Result.CONFLICT;
        var residents=VillageRenovationAccommodation.residents(level,upgrade);
        var homes=new LinkedHashMap<UUID,BlockPos>();
        for(var resident:residents) {
            if(journal.forResident(resident.getUUID()).isPresent())return Result.CONFLICT;
            var home=resident.getBrain().getMemory(MemoryModuleType.HOME);
            if(home.isEmpty()||homes.containsValue(home.get().pos()))return Result.CONFLICT;
            homes.put(resident.getUUID(),home.get().pos());
        }
        var occupied=level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),origin,width+height,
            PoiManager.Occupancy.IS_OCCUPIED).map(p->p.getPos())
            .filter(p->site.intersects(new net.minecraft.world.phys.AABB(p))).collect(java.util.stream.Collectors.toSet());
        if(!occupied.equals(new HashSet<>(homes.values())))return Result.CONFLICT;
        var spare=VillageRenovationAccommodation.survey(level,start,upgrade).spareHomes().stream()
            .filter(p->!site.inflate(1).intersects(new net.minecraft.world.phys.AABB(p)))
            .filter(p->!VillageRenovationRecovery.inActiveSite(data,p))
            .filter(p->level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.BedBlock
                &&level.getBlockState(p).getValue(net.minecraft.world.level.block.BedBlock.PART)
                    ==net.minecraft.world.level.block.state.properties.BedPart.HEAD).toList();
        if(!reservations.reserve(level,start,origin,spare,homes.size()))return Result.NEEDS_ACCOMMODATION;
        if(!data.reserveRenovation(start,upgrade,homes)) {
            reservations.release(start,origin);
            return Result.CONFLICT;
        }
        var selected=reservations.reserved(start,origin).stream()
            .sorted(Comparator.comparingLong(BlockPos::asLong)).toList();
        int index=0;
        for(var entry:homes.entrySet()) {
            if(!journal.assign(start,origin,entry.getKey(),entry.getValue(),selected.get(index++)))
                return Result.CONFLICT; // Retain project and reservations for reconciliation.
        }
        data.setEmergencyBedNeeded(start,false);
        return Result.PREPARED;
    }
}
