package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;

/** Cooperative exclusion restored from the persisted active project, independently of its builder. */
public final class VillageConstructionExclusion {
    private VillageConstructionExclusion() {}

    public static boolean evacuate(ServerLevel level,ChunkPos settlement,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(settlement))return false;
        var renovation=data.renovation(settlement);
        if(renovation==null)return false;
        if(renovation.step()>=VillageRenovationPlan.changes(renovation.upgrade()).size())return true;
        if(!VillageRenovationPlan.loadedSite(level,renovation.upgrade()))return false;
        AABB site=VillageResidentRelocation.footprint(renovation.upgrade());
        boolean clear=true;
        var journal=VillageResidentAssignments.get(level);
        for(Villager resident:level.getEntitiesOfClass(Villager.class,site.inflate(5),Villager::isAlive)) {
            if(resident==builder)continue;
            boolean inside=site.intersects(resident.getBoundingBox());
            if(inside)clear=false;
            boolean entering=VillageRenovationNavigation.routeEnters(resident,site);
            if(!inside&&!entering)continue;
            if(resident.isTrading()||!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                    ||level.getRaidAt(resident.blockPosition())!=null
                    ||!level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                        resident.getBoundingBox().inflate(8),net.minecraft.world.entity.monster.Monster::isAlive).isEmpty())continue;
            var assignment=journal.forResident(resident.getUUID());
            if(assignment.isPresent()&&assignment.get().settlement()==settlement.toLong()
                    &&assignment.get().origin().asLong()==renovation.upgrade().origin()) {
                var a=assignment.get();
                // Do not remove someone from their still-assigned original HOME before
                // the relocation transaction acquires safe alternative accommodation.
                if(a.stage()==VillageResidentAssignments.Stage.RESERVED&&!data.renovationStarted(settlement))continue;
                if(a.stage()==VillageResidentAssignments.Stage.RELOCATING||(a.stage()==VillageResidentAssignments.Stage.CLEARED&&inside)) {
                    if(!inside&&entering) {
                        resident.getNavigation().stop();resident.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                    }
                    VillageResidentRelocation.step(level,resident,a,renovation.upgrade());continue;
                }
                // A cleared villager outside the site still needs inbound-route interception.
            }
            var brain=resident.getBrain();
            if(!data.renovationStarted(settlement)&&brain.getMemory(MemoryModuleType.HOME)
                    .filter(h->h.dimension().equals(level.dimension())&&site.intersects(new AABB(h.pos()))).isPresent())continue;
            var path=resident.getNavigation().getPath();
            boolean endsInside=path!=null&&!path.isDone()&&site.intersects(new AABB(path.getTarget()));
            boolean memoryInside=brain.getMemory(MemoryModuleType.WALK_TARGET)
                .map(t->site.intersects(new AABB(t.getTarget().currentBlockPosition()))).orElse(false);
            // Keep an already-outbound route intact; interrupt inbound paths even when
            // their ultimate destination is on the other side of the construction area.
            if((!inside&&entering)||endsInside||memoryInside) {
                resident.getNavigation().stop();
                brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            }
            if(resident.isSleeping())resident.stopSleeping();
            BlockPos target=null;
            var home=brain.getMemory(MemoryModuleType.HOME);
            if(home.isPresent()&&home.get().dimension().equals(level.dimension())) {
                BlockPos p=home.get().pos();
                if(level.hasChunkAt(p)&&!site.inflate(1).intersects(new AABB(p)))target=p;
            }
            if(target!=null&&VillageRenovationNavigation.stalled(level,resident,VillageRenovationNavigation.Mode.EXCLUDE,target))target=null;
            if(target==null) {
                BlockPos base=resident.blockPosition();
                // Stop at the first viable ring rather than sweeping the entire volume.
                for(int radius=0;radius<=8&&target==null;radius++) {
                    double best=Double.MAX_VALUE;
                    for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)for(int dy=-2;dy<=2;dy++) {
                        if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;
                        BlockPos p=base.offset(dx,dy,dz);
                        if(site.inflate(1).intersects(new AABB(p))||!VillageRenovationNavigation.standing(level,p)
                                ||VillageRenovationRecovery.inActiveSite(data,p))continue;
                        double distance=p.distSqr(base);
                        if(distance<best){best=distance;target=p;}
                    }
                }
            }
            if(target!=null)VillageRenovationNavigation.move(level,resident,target,VillageRenovationNavigation.Mode.EXCLUDE,
                p->!site.inflate(1).intersects(new AABB(p))&&!VillageRenovationRecovery.inActiveSite(data,p));
        }
        return clear;
    }
}
