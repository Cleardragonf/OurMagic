package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Read-only inspection. No completion, resource consumption or HOME transfer. */
public final class VillageRenovationInspection {
    private VillageRenovationInspection() {}
    public enum Status { WAITING, STRUCTURE_MISMATCH, ACCESS_BLOCKED, NEEDS_BEDS, PENDING_HOME, READY }
    public record Report(Status status,List<BlockPos> homes,int required) {}
    private static boolean loaded(ServerLevel l,BlockPos p) {
        return l.hasChunkAt(p)&&!l.isOutsideBuildHeight(p)&&l.getWorldBorder().isWithinBounds(p);
    }
    private static boolean standing(ServerLevel l,BlockPos p) {
        return loaded(l,p)&&loaded(l,p.above())&&loaded(l,p.below())
            &&l.getBlockState(p).getCollisionShape(l,p).isEmpty()
            &&l.getBlockState(p.above()).getCollisionShape(l,p.above()).isEmpty()
            &&l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP);
    }
    public static Report inspect(ServerLevel l,ChunkPos s) {
        var data=VillageDevelopmentData.get(l);
        if(!data.contains(s)||data.renovation(s)==null)return new Report(Status.WAITING,List.of(),0);
        var r=data.renovation(s);var u=r.upgrade();
        int required=VillageDevelopmentData.plannedHousingCapacity(u.target());
        if(r.step()<VillageRenovationPlan.changes(u).size())return new Report(Status.WAITING,List.of(),required);
        BlockPos origin=BlockPos.of(u.origin());
        var ownership=VillageConstructionOwnership.get(l);
        var layout=new LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        for(var step:VillageConstructionTemplates.steps(u.target()))layout.put(step.offset(),step.state());
        for(var entry:layout.entrySet()) {
            BlockPos p=origin.offset(entry.getKey());
            if(!loaded(l,p))return new Report(Status.WAITING,List.of(),required);
            if(!ownership.owns(s,p)||!VillageRenovationPlan.sameState(l.getBlockState(p),entry.getValue()))
                return new Report(Status.STRUCTURE_MISMATCH,List.of(),required);
        }
        int width=VillageConstructionTemplates.width(u.target()),height=VillageConstructionTemplates.height(u.target());
        BlockPos entrance=origin.offset(width/2,1,0);
        if(!standing(l,entrance)||(!standing(l,entrance.north())&&!standing(l,entrance.north().below()))||!standing(l,entrance.south()))
            return new Report(Status.ACCESS_BLOCKED,List.of(),required);
        var homes=new ArrayList<BlockPos>();boolean pending=false;
        for(int x=1;x<width-1;x++)for(int z=1;z<width-1;z++)for(int y=1;y<height;y++) {
            BlockPos p=origin.offset(x,y,z);
            if(!loaded(l,p))return new Report(Status.WAITING,List.of(),required);
            var state=l.getBlockState(p);
            if(!(state.getBlock() instanceof BedBlock)||state.getValue(BedBlock.PART)!=BedPart.HEAD)continue;
            Direction d=state.getValue(BedBlock.FACING);BlockPos f=p.relative(d.getOpposite());
            if(f.getX()<=origin.getX()||f.getX()>=origin.getX()+width-1
                ||f.getZ()<=origin.getZ()||f.getZ()>=origin.getZ()+width-1)continue;
            var result=VillageRenovationBeds.verifyHome(l,s,f,d);
            if(result==VillageRenovationBeds.Result.PENDING_HOME){pending=true;continue;}
            if(result!=VillageRenovationBeds.Result.READY)continue;
            if(!standing(l,f.relative(d.getClockWise()))&&!standing(l,f.relative(d.getCounterClockWise()))
                &&!standing(l,f.relative(d.getOpposite())))continue;
            homes.add(p);
        }
        homes.sort(Comparator.comparingLong(BlockPos::asLong));
        return new Report(homes.size()>=required?Status.READY:pending?Status.PENDING_HOME:Status.NEEDS_BEDS,
            List.copyOf(homes),required);
    }
}
