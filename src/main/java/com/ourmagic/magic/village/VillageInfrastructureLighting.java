package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import static com.ourmagic.magic.village.VillageInfrastructureData.Kind;

final class VillageInfrastructureLighting {
    static boolean plan(ServerLevel l,VillageDevelopmentData d,VillageInfrastructureData infra,ChunkPos start){
        var cells=infra.cells(start);
        for(var e:cells){
            var road=BlockPos.of(e.getKey());
            if(!e.getValue().kind().road()||!l.hasChunkAt(road)||!e.getValue().kind().matches(l.getBlockState(road)))continue;
            if(l.getBrightness(LightLayer.BLOCK,road.above())>=7)continue;
            if(cells.stream().anyMatch(c->(c.getValue().kind()==Kind.LANTERN||c.getValue().kind()==Kind.ARCANE_LAMP)
                &&BlockPos.of(c.getKey()).distSqr(road)<64))continue;
            for(Direction dir:Direction.Plane.HORIZONTAL){
                var base=VillageInfrastructurePlanner.ground(l,road.getX()+dir.getStepX(),road.getZ()+dir.getStepZ());
                if(base==null||!VillageInfrastructurePlanner.natural(l.getBlockState(base))||Math.abs(base.getY()-road.getY())>1)continue;
                var work=new ArrayList<VillageInfrastructureData.Task>();
                for(int y=1;y<=3;y++){
                    BlockPos p=base.above(y);
                    if(!VillageInfrastructurePlanner.safe(l,d,infra,start,p)||!l.isEmptyBlock(p)){work.clear();break;}
                    work.add(VillageInfrastructurePlanner.task(l,p,y<3?Kind.POST:Kind.LANTERN));
                }
                if(infra.enqueue(start,work))return true;
            }
        }
        if(d.population(start)>=41)for(var e:cells){
            var p=BlockPos.of(e.getKey());
            if(e.getValue().kind()==Kind.LANTERN&&VillageInfrastructurePlanner.safe(l,d,infra,start,p)
                &&e.getValue().kind().matches(l.getBlockState(p))
                &&infra.enqueue(start,List.of(VillageInfrastructurePlanner.task(l,p,Kind.ARCANE_LAMP))))return true;
        }
        return false;
    }
}
