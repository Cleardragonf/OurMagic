package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import java.util.HashSet;

public final class VillageRenovationCompletion {
    private VillageRenovationCompletion() {}
    public static boolean step(ServerLevel level,ChunkPos start,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        var r=data.renovation(start);
        if(r==null||r.step()<VillageRenovationPlan.changes(r.upgrade()).size())return false;
        var u=r.upgrade();BlockPos origin=BlockPos.of(u.origin());
        var report=VillageRenovationInspection.inspect(level,start);
        if(report.status()==VillageRenovationInspection.Status.NEEDS_BEDS) {
            int width=VillageConstructionTemplates.width(u.target());
            int height=VillageConstructionTemplates.height(u.target());
            for(int y=1;y<height;y+=4)for(int x=2;x<width-1;x++)for(int z=1;z<width-2;z++) {
                BlockPos f=origin.offset(x,y,z);
                if(!level.hasChunkAt(f)||!level.hasChunkAt(f.south())
                    ||!level.isEmptyBlock(f)||!level.isEmptyBlock(f.south()))continue;
                var result=VillageRenovationBeds.place(level,start,f,Direction.SOUTH);
                if(result==VillageRenovationBeds.Result.READY||result==VillageRenovationBeds.Result.PENDING_HOME)return false;
            }
            return false;
        }
        if(report.status()!=VillageRenovationInspection.Status.READY)return false;
        var journal=VillageResidentAssignments.get(level);
        var assignments=journal.forProject(start,origin);
        var used=new HashSet<BlockPos>();
        for(var a:assignments)journal.destination(a.resident()).ifPresent(used::add);
        for(var a:assignments) {
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive())return false;
            var destination=journal.destination(a.resident());
            if(destination.isEmpty()) {
                if(a.stage()!=VillageResidentAssignments.Stage.CLEARED)return false;
                destination=report.homes().stream().filter(p->!used.contains(p))
                    .filter(p->level.getPoiManager().getInRange(t->t.is(PoiTypes.HOME),p,1,PoiManager.Occupancy.HAS_SPACE)
                        .anyMatch(q->q.getPos().equals(p))).findFirst();
                if(destination.isEmpty()||!journal.reserveDestination(a.resident(),destination.get()))return false;
                used.add(destination.get());
            }
            if(!report.homes().contains(destination.get()))return false;
            if(VillageResidentReturn.step(level,resident,a,u,destination.get())!=VillageResidentReturn.Result.RETURNED)return false;
        }
        if(!VillageRenovationReservationLifecycle.releaseCompleted(level,start,origin))return false;
        return data.finishRenovation(start);
    }
}
