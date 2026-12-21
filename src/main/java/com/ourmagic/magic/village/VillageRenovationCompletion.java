package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;

public final class VillageRenovationCompletion {
    private VillageRenovationCompletion() {}
    public static boolean step(ServerLevel level,ChunkPos start,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        var r=data.renovation(start);
        if(r==null||r.step()<VillageRenovationPlan.changes(r.upgrade()).size())return false;
        var u=r.upgrade();BlockPos origin=BlockPos.of(u.origin());
        var journal=VillageResidentAssignments.get(level);
        // Recovery may have reassigned a resident after their return bed was damaged.
        // Finish that temporary relocation before beginning (or resuming) the return.
        boolean cleared=true;
        for(var a:journal.forProject(start,origin)) {
            if(a.stage()!=VillageResidentAssignments.Stage.RESERVED&&a.stage()!=VillageResidentAssignments.Stage.RELOCATING)continue;
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive()
                    ||VillageResidentRelocation.step(level,resident,a,u)!=VillageResidentRelocation.Result.CLEARED)cleared=false;
        }
        if(!cleared)return false;
        var report=VillageRenovationInspection.inspect(level,start);
        if(report.status()==VillageRenovationInspection.Status.NEEDS_BEDS) {
            furnish(level,start,builder,u);return false;
        }
        if(report.status()!=VillageRenovationInspection.Status.READY)return false;
        var assignments=journal.forProject(start,origin);
        var reservations=VillageAccommodationReservations.get(level);
        boolean needsReturnBed=false;
        boolean returned=true;
        for(var a:assignments) {
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive()){returned=false;continue;}
            var destination=journal.destination(a.resident());
            if(destination.isEmpty()) {
                if(a.stage()!=VillageResidentAssignments.Stage.CLEARED){returned=false;continue;}
                var otherHomes=VillageRenovationRecovery.otherHomes(level,resident.getUUID());
                destination=report.homes().stream().filter(p->!journal.isBedAssigned(p)&&reservations.available(p)
                        &&!otherHomes.contains(p))
                    .filter(p->level.getPoiManager().getInRange(t->t.is(PoiTypes.HOME),p,1,PoiManager.Occupancy.HAS_SPACE)
                        .anyMatch(q->q.getPos().equals(p))).findFirst();
                if(destination.isEmpty()){needsReturnBed=true;returned=false;continue;}
                if(!journal.reserveDestination(a.resident(),destination.get())){returned=false;continue;}
            }
            if(VillageRenovationNavigation.stalled(level,resident,VillageRenovationNavigation.Mode.RETURN,destination.get())) {
                BlockPos previous=destination.get();
                var alternatives=report.homes().stream().filter(p->!p.equals(previous)&&!journal.isBedAssigned(p)
                        &&reservations.available(p)).toList();
                int cursor=alternatives.isEmpty()?0:Math.floorMod((int)(level.getGameTime()/200)+resident.getUUID().hashCode(),alternatives.size());
                for(int i=0;i<Math.min(4,alternatives.size());i++) {
                    BlockPos alternative=alternatives.get((cursor+i)%alternatives.size());
                    if(VillageResidentReturn.retarget(level,resident,a,u,previous,alternative)) {
                        destination=java.util.Optional.of(alternative);break;
                    }
                }
            }
            if(!report.homes().contains(destination.get())){returned=false;continue;}
            if(VillageResidentReturn.step(level,resident,a,u,destination.get())!=VillageResidentReturn.Result.RETURNED)returned=false;
        }
        if(needsReturnBed){furnish(level,start,builder,u);return false;}
        if(!returned||!VillageRenovationReservationLifecycle.verifiedCompleted(level,start,origin))return false;
        if(!data.finishRenovation(start))return false;
        VillageRenovationReservationLifecycle.cleanupFinished(level,start,origin);
        return true;
    }
    private static void furnish(ServerLevel level,ChunkPos start,Villager builder,VillageDevelopmentData.HousingUpgrade u) {
        var data=VillageDevelopmentData.get(level);
        if(builder==null||!VillageRenovationNavigation.safe(level,builder))return;
        if(data.stock(start,VillageDevelopmentData.Resource.WOOD)<VillageDevelopmentData.BED_WOOD_COST) {
            data.setEmergencyBedNeeded(start,true);return;
        }
        BlockPos origin=BlockPos.of(u.origin());
        int width=VillageConstructionTemplates.width(u.target()),height=VillageConstructionTemplates.height(u.target());
        for(int y=1;y<height;y+=4)for(int x=2;x<width-1;x++)for(int z=1;z<width-2;z++) {
            if(x==width/2)continue; // leave the doorway corridor clear
            BlockPos f=origin.offset(x,y,z);
            if(!VillageRenovationBeds.canPlace(level,f,Direction.SOUTH))continue;
            if(!VillageRenovationCoordinator.withinReach(builder,f)) {
                if(VillageRenovationCoordinator.approach(level,builder,f))return;
                continue;
            }
            var result=VillageRenovationBeds.place(level,start,f,Direction.SOUTH,builder);
            if(result==VillageRenovationBeds.Result.READY||result==VillageRenovationBeds.Result.PENDING_HOME) {
                data.setEmergencyBedNeeded(start,false);return;
            }
        }
    }
}
