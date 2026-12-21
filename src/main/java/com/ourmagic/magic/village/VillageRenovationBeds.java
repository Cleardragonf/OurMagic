package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

/** Server-thread furnishing operations; coordinator must select and inspect the property. */
public final class VillageRenovationBeds {
    private VillageRenovationBeds() {}
    public enum Result { WAITING, CONFLICT, REMOVED, PENDING_HOME, READY }
    private static boolean loaded(ServerLevel l,BlockPos p) {
        return l.hasChunkAt(p)&&!l.isOutsideBuildHeight(p)&&l.getWorldBorder().isWithinBounds(p);
    }
    private static boolean pair(ServerLevel l,BlockPos f,BlockPos h,Direction d) {
        if(!loaded(l,f)||!loaded(l,h))return false;
        var a=l.getBlockState(f);var b=l.getBlockState(h);
        return a.getBlock() instanceof BedBlock&&a.getBlock()==b.getBlock()
            &&a.getValue(BedBlock.PART)==BedPart.FOOT&&b.getValue(BedBlock.PART)==BedPart.HEAD
            &&a.getValue(BedBlock.FACING)==d&&b.getValue(BedBlock.FACING)==d;
    }
    private static boolean owned(ServerLevel l,ChunkPos s,BlockPos f,BlockPos h) {
        var o=VillageConstructionOwnership.get(l);return o.owns(s,f)&&o.owns(s,h);
    }
    private static boolean clear(ServerLevel l,BlockPos p) {
        return loaded(l,p)&&loaded(l,p.above())&&loaded(l,p.below())
            &&l.isEmptyBlock(p)&&l.isEmptyBlock(p.above())
            &&l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP)
            &&l.getEntities(null,new AABB(p).expandTowards(0,1,0)).isEmpty();
    }
    private static boolean claimed(ServerLevel l,BlockPos h) {
        if(l.getPoiManager().getInRange(t->t.is(PoiTypes.HOME),h,1,PoiManager.Occupancy.IS_OCCUPIED)
            .anyMatch(p->p.getPos().equals(h)))return true;
        for(var e:l.getAllEntities())if(e instanceof Villager v&&v.isAlive()
            &&v.getBrain().getMemory(MemoryModuleType.HOME)
                .filter(p->p.dimension().equals(l.dimension())&&p.pos().equals(h)).isPresent())return true;
        return false;
    }
    private static boolean authorized(ServerLevel l,ChunkPos s,BlockPos f,BlockPos h,Villager builder,boolean removal) {
        var data=VillageDevelopmentData.get(l);
        if(!data.contains(s)||!l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                ||l.getRaidAt(f)!=null)return false;
        var r=data.renovation(s);
        if(r==null)return false;
        var bounds=VillageResidentRelocation.footprint(r.upgrade());
        if(!bounds.intersects(new AABB(f))||!bounds.intersects(new AABB(h)))return false;
        if(!removal)return true; // Furnishing only replaces empty, individually clear cells.
        for(var a:VillageResidentAssignments.get(l).forProject(s,BlockPos.of(r.upgrade().origin()))) {
            if(a.stage()!=VillageResidentAssignments.Stage.CLEARED
                ||!(l.getEntity(a.resident()) instanceof Villager v)||!v.isAlive()
                ||(v!=builder&&bounds.intersects(v.getBoundingBox())))return false;
        }
        return l.getEntitiesOfClass(Villager.class,bounds,v->v.isAlive()&&v!=builder).isEmpty();
    }
    public static Result verifyHome(ServerLevel l,ChunkPos s,BlockPos f,Direction d) {
        if(!d.getAxis().isHorizontal())return Result.CONFLICT;
        BlockPos h=f.relative(d);
        if(!loaded(l,f)||!loaded(l,h))return Result.WAITING;
        if(!pair(l,f,h,d)||!owned(l,s,f,h))return Result.CONFLICT;
        return l.getPoiManager().exists(h,t->t.is(PoiTypes.HOME))?Result.READY:Result.PENDING_HOME;
    }
    public static Result remove(ServerLevel l,ChunkPos s,BlockPos f,Direction d,Villager builder) {
        if(!d.getAxis().isHorizontal())return Result.CONFLICT;
        BlockPos h=f.relative(d);
        if(!loaded(l,f)||!loaded(l,h)||!authorized(l,s,f,h,builder,true))return Result.WAITING;
        if(!pair(l,f,h,d)||!owned(l,s,f,h))return Result.CONFLICT;
        var a=l.getBlockState(f);var b=l.getBlockState(h);
        if(claimed(l,h)||a.getValue(BedBlock.OCCUPIED)||b.getValue(BedBlock.OCCUPIED)
            ||!l.getEntities(null,new AABB(f)).isEmpty()||!l.getEntities(null,new AABB(h)).isEmpty())return Result.WAITING;
        VillageDevelopmentData.get(l).markRenovationStarted(s);
        if(!l.setBlock(f,Blocks.AIR.defaultBlockState(),18))return Result.WAITING;
        if(!l.setBlock(h,Blocks.AIR.defaultBlockState(),18)) {
            l.setBlock(f,a,18);return Result.CONFLICT;
        }
        var o=VillageConstructionOwnership.get(l);o.revoke(f);o.revoke(h);
        l.updateNeighborsAt(f,Blocks.AIR);l.updateNeighborsAt(h,Blocks.AIR);
        return Result.REMOVED;
    }
    static boolean canPlace(ServerLevel l,BlockPos f,Direction d) {
        BlockPos h=f.relative(d);
        return clear(l,f)&&clear(l,h)&&!claimed(l,h)&&!l.getPoiManager().exists(h,t->t.is(PoiTypes.HOME))
            &&(clear(l,f.relative(d.getClockWise()))||clear(l,f.relative(d.getCounterClockWise()))
                ||clear(l,f.relative(d.getOpposite())));
    }
    public static Result place(ServerLevel l,ChunkPos s,BlockPos f,Direction d,Villager builder) {
        if(!d.getAxis().isHorizontal())return Result.CONFLICT;
        BlockPos h=f.relative(d);
        if(!loaded(l,f)||!loaded(l,h)||!authorized(l,s,f,h,builder,false))return Result.WAITING;
        var data=VillageDevelopmentData.get(l);
        var r=data.renovation(s);
        if(r.step()<VillageRenovationPlan.changes(r.upgrade()).size())return Result.WAITING;
        if(pair(l,f,h,d))return verifyHome(l,s,f,d);
        if(!canPlace(l,f,d))return Result.WAITING;
        int wood=VillageDevelopmentData.BED_WOOD_COST;
        if(!data.consume(s,wood,0))return Result.WAITING;
        var a=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,d).setValue(BedBlock.PART,BedPart.FOOT);
        if(!l.setBlock(f,a,18)) {
            data.deposit(s,VillageDevelopmentData.Resource.WOOD,wood);return Result.WAITING;
        }
        if(!l.setBlock(h,a.setValue(BedBlock.PART,BedPart.HEAD),18)) {
            if(l.setBlock(f,Blocks.AIR.defaultBlockState(),18))data.deposit(s,VillageDevelopmentData.Resource.WOOD,wood);
            return Result.CONFLICT;
        }
        var o=VillageConstructionOwnership.get(l);o.record(s,f);o.record(s,h);
        l.updateNeighborsAt(f,Blocks.RED_BED);l.updateNeighborsAt(h,Blocks.RED_BED);
        return verifyHome(l,s,f,d);
    }
}
