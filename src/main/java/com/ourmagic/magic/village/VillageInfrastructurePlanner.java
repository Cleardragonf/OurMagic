package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import static com.ourmagic.magic.village.VillageInfrastructureData.Kind;

/** Loaded-area, bounded terrain routing. Plans are intentions, never block mutations. */
public final class VillageInfrastructurePlanner {
    private VillageInfrastructurePlanner(){}
    static BlockPos ground(ServerLevel l,int x,int z){
        if(!l.hasChunk(x>>4,z>>4))return null;
        return new BlockPos(x,l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-1,z);
    }
    static boolean natural(BlockState s){return s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.DIRT)||s.is(Blocks.COARSE_DIRT);}
    static boolean safe(ServerLevel l,VillageDevelopmentData d,VillageInfrastructureData infra,ChunkPos start,BlockPos p){
        return l.hasChunkAt(p)&&!l.isOutsideBuildHeight(p)&&l.getWorldBorder().isWithinBounds(p)
            &&Math.abs((long)p.getX()-start.getMinBlockX()-8)<=46&&Math.abs((long)p.getZ()-start.getMinBlockZ()-8)<=46
            &&!infra.protectedAt(p)&&!d.inActiveConstruction(p)&&l.getBlockEntity(p)==null
            &&(infra.cell(p)==null||infra.cell(p).settlement()==start.toLong());
    }
    static VillageInfrastructureData.Task task(ServerLevel l,BlockPos p,Kind k){
        return new VillageInfrastructureData.Task(p,k,VillageInfrastructureData.blockId(l.getBlockState(p)));
    }
    static BlockPos surface(ServerLevel l,VillageDevelopmentData d,VillageInfrastructureData infra,ChunkPos start,int x,int z){
        BlockPos p=ground(l,x,z);if(p==null)return null;
        var s=l.getBlockState(p);var cell=infra.cell(p);
        if(s.is(Blocks.WATER)){
            if(!l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP)
                &&(!l.getBlockState(p.below()).is(Blocks.WATER)||!l.getBlockState(p.below(2)).isFaceSturdy(l,p.below(2),Direction.UP)))return null;
            p=p.above();
        } else if(!natural(s)&&!s.is(Blocks.DIRT_PATH)&&(cell==null||!cell.kind().road()||!cell.kind().matches(s)))return null;
        return safe(l,d,infra,start,p)&&l.isEmptyBlock(p.above())&&l.isEmptyBlock(p.above(2))?p:null;
    }
    static void plan(ServerLevel l,VillageDevelopmentData d,ChunkPos start,BlockPos center){
        var infra=VillageInfrastructureData.get(l);
        if(d.population(start)<4||infra.next(start)!=null||d.activeBuild(start)!=null||d.renovation(start)!=null)return;
        // Defense takes precedence over new roads and lighting until the ring is verified.
        if(d.wallEligible(start)&&!VillagePerimeter.ringReady(l,d,start)){
            VillagePerimeter.plan(l,d,infra,start,center);
            return;
        }
        int turn=infra.turn(start);
        if(turn%3==1&&VillageInfrastructureLighting.plan(l,d,infra,start))return;
        if(turn%3==2&&VillagePerimeter.plan(l,d,infra,start,center))return;
        var roads=new HashSet<Long>();
        for(var e:infra.cells(start))if(e.getValue().kind().road()&&l.hasChunkAt(BlockPos.of(e.getKey()))&&e.getValue().kind().matches(l.getBlockState(BlockPos.of(e.getKey()))))roads.add(e.getKey());
        // Include existing vanilla paths without altering them.
        for(int x=-24;x<=24;x++)for(int z=-24;z<=24;z++){
            var p=ground(l,center.getX()+x,center.getZ()+z);
            if(p!=null&&l.getBlockState(p).is(Blocks.DIRT_PATH))roads.add(p.asLong());
        }
        var destinations=new LinkedHashMap<Long,VillageDevelopmentData.ProjectType>();
        for(long p:d.cottages(start))destinations.put(p,VillageDevelopmentData.ProjectType.COTTAGE);
        destinations.putAll(d.residences(start));destinations.putAll(d.completedBuildings(start));
        for(var entry:destinations.entrySet()){
            BlockPos origin=BlockPos.of(entry.getKey());
            BlockPos from=surface(l,d,infra,start,origin.getX()+VillageConstructionTemplates.width(entry.getValue())/2,origin.getZ()-1);
            if(from==null||roads.contains(from.asLong()))continue;
            var route=route(l,d,infra,start,from,roads,center);
            if(route.isEmpty())continue;
            var tasks=new ArrayList<VillageInfrastructureData.Task>();
            for(BlockPos p:route){
                if(roads.contains(p.asLong()))continue;
                Kind kind=l.isEmptyBlock(p)?Kind.BRIDGE:roadKind(d.population(start));
                tasks.add(task(l,p,kind));
            }
            if(d.population(start)>=21){
                var positions=new HashSet<BlockPos>();for(var t:tasks)positions.add(t.pos());
                for(BlockPos p:route){
                    if(tasks.size()>=128)break;
                    for(Direction dir:List.of(Direction.EAST,Direction.SOUTH)){
                        var q=surface(l,d,infra,start,p.getX()+dir.getStepX(),p.getZ()+dir.getStepZ());
                        if(q!=null&&q.getY()==p.getY()&&natural(l.getBlockState(q))&&infra.cell(q)==null&&positions.add(q)){
                            tasks.add(task(l,q,roadKind(d.population(start))));break;
                        }
                    }
                }
            }
            if(infra.enqueue(start,tasks))return;
        }
        // Seed an actual street if no structures are registered yet.
        if(roads.isEmpty()){
            var tasks=new ArrayList<VillageInfrastructureData.Task>();
            for(int i=-3;i<=3;i++){
                var p=surface(l,d,infra,start,center.getX()+i,center.getZ());
                if(p==null)break;
                tasks.add(task(l,p,l.isEmptyBlock(p)?Kind.BRIDGE:roadKind(d.population(start))));
            }
            if(infra.enqueue(start,tasks))return;
        }
        for(var e:infra.cells(start)){
            var p=BlockPos.of(e.getKey());var k=e.getValue().kind();
            if(!k.road()||!safe(l,d,infra,start,p))continue;
            var s=l.getBlockState(p);
            if(k==Kind.BRIDGE)continue;
            if(k.matches(s)&&k.ordinal()<roadKind(d.population(start)).ordinal()&&infra.enqueue(start,List.of(task(l,p,roadKind(d.population(start))))))return;
            if(!k.matches(s)&&natural(s)&&infra.enqueue(start,List.of(task(l,p,k))))return;
        }
    }
    private static Kind roadKind(int p){return p>=41?Kind.PAVING:p>=21?Kind.GRAVEL:Kind.PATH;}
    private static List<BlockPos> route(ServerLevel l,VillageDevelopmentData d,VillageInfrastructureData infra,ChunkPos start,BlockPos from,Set<Long> roads,BlockPos center){
        var queue=new ArrayDeque<BlockPos>();var parent=new HashMap<BlockPos,BlockPos>();queue.add(from);parent.put(from,from);
        BlockPos finish=null;
        while(!queue.isEmpty()&&parent.size()<1600){
            BlockPos p=queue.remove();
            if(roads.contains(p.asLong())||(roads.isEmpty()&&Math.abs(p.getX()-center.getX())+Math.abs(p.getZ()-center.getZ())<=3)){finish=p;break;}
            for(Direction dir:Direction.Plane.HORIZONTAL){
                BlockPos q=surface(l,d,infra,start,p.getX()+dir.getStepX(),p.getZ()+dir.getStepZ());
                if(q!=null&&Math.abs(q.getY()-p.getY())<=1&&!parent.containsKey(q)){parent.put(q,p);queue.add(q);}
            }
        }
        if(finish==null)return List.of();
        var result=new ArrayList<BlockPos>();for(BlockPos p=finish;;p=parent.get(p)){result.add(p);if(p.equals(from))break;}
        return result.size()>128?List.of():result;
    }
}
