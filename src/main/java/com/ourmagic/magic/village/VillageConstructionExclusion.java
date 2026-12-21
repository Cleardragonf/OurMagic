package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/** Cooperative AI exclusion; callers must still gate every destructive operation on clearance. */
public final class VillageConstructionExclusion {
    private VillageConstructionExclusion() {}

    public static boolean evacuate(ServerLevel level,ChunkPos settlement,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(settlement))return false;
        var renovation=data.renovation(settlement);
        if(renovation==null)return false;
        AABB site=VillageResidentRelocation.footprint(renovation.upgrade());
        boolean clear=true;
        for(Villager resident:level.getEntitiesOfClass(Villager.class,site.inflate(3),Villager::isAlive)) {
            if(resident==builder)continue;
            boolean inside=site.intersects(resident.getBoundingBox());
            if(inside)clear=false;
            var brain=resident.getBrain();
            boolean entering=brain.getMemory(MemoryModuleType.WALK_TARGET)
                .map(t->site.intersects(new AABB(t.getTarget().currentBlockPosition()))).orElse(false);
            var path=resident.getNavigation().getPath();
            if(path!=null && !path.isDone() && site.intersects(new AABB(path.getTarget())))entering=true;
            if(!inside&&!entering)continue;
            if(resident.isTrading())continue;
            if(resident.isSleeping())resident.stopSleeping();
            resident.getNavigation().stop();
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
            BlockPos target=null;
            var home=brain.getMemory(MemoryModuleType.HOME);
            if(home.isPresent() && home.get().dimension().equals(level.dimension())) {
                BlockPos p=home.get().pos();
                if(level.hasChunkAt(p)&&!site.inflate(1).intersects(new AABB(p)))target=p;
            }
            if(target==null) {
                double best=Double.MAX_VALUE;
                BlockPos base=resident.blockPosition();
                for(int dx=-8;dx<=8;dx++)for(int dz=-8;dz<=8;dz++) {
                    BlockPos p=base.offset(dx,0,dz);
                    if(site.inflate(1).intersects(new AABB(p))||!level.hasChunkAt(p)
                            ||!level.getWorldBorder().isWithinBounds(p)
                            ||level.isOutsideBuildHeight(p.below())||level.isOutsideBuildHeight(p.above()))continue;
                    if(!level.getBlockState(p).isAir()||!level.getBlockState(p.above()).isAir()
                            ||!level.getBlockState(p.below()).isFaceSturdy(level,p.below(),net.minecraft.core.Direction.UP))continue;
                    double distance=p.distSqr(base);
                    if(distance<best){best=distance;target=p;}
                }
            }
            if(target!=null)brain.setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(target,0.6F,1));
        }
        return clear;
    }
}
