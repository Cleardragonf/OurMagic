package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.ourmagic.magic.village.VillageInfrastructureData.Kind;

/** Incremental outer rings, retaining inner defenses when villages grow. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillagePerimeter {
    static boolean plan(ServerLevel l,VillageDevelopmentData d,VillageInfrastructureData infra,ChunkPos start,BlockPos center){
        if(!d.wallEligible(start))return false;
        int r=VillagePhaseVPolicy.defenseRadius(d.population(start));
        var buildings=new java.util.HashMap<Long,VillageDevelopmentData.ProjectType>(d.completedBuildings(start));
        buildings.putAll(d.residences(start));for(long p:d.cottages(start))buildings.put(p,VillageDevelopmentData.ProjectType.COTTAGE);
        for(var e:buildings.entrySet()){BlockPos p=BlockPos.of(e.getKey());int w=VillageConstructionTemplates.width(e.getValue());
            r=Math.max(r,Math.min(46,Math.max(Math.max(Math.abs(p.getX()-center.getX()),Math.abs(p.getZ()-center.getZ())),Math.max(Math.abs(p.getX()+w-center.getX()),Math.abs(p.getZ()+w-center.getZ())))+2));}
        r=Math.min(46,r);
        var occupied=new HashMap<Long,BlockPos>();
        for(var e:infra.cells(start)){
            if(e.getValue().kind()==Kind.WALL||e.getValue().kind().gate()){
                BlockPos p=BlockPos.of(e.getKey());
                occupied.merge(new BlockPos(p.getX(),0,p.getZ()).asLong(),p,(a,b)->a.getY()<=b.getY()?a:b);
            }
        }
        var tasks=new ArrayList<VillageInfrastructureData.Task>();
        for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.abs(dx)!=r&&Math.abs(dz)!=r)continue;
            int x=center.getX()+dx,z=center.getZ()+dz;
            BlockPos prior=occupied.get(new BlockPos(x,0,z).asLong());
            BlockPos base=prior==null?VillageInfrastructurePlanner.ground(l,x,z):prior.below();if(base==null||!l.hasChunkAt(base))continue;
            var s=l.getBlockState(base);var c=infra.cell(base);
            boolean road=s.is(net.minecraft.world.level.block.Blocks.DIRT_PATH)||(c!=null&&c.kind().road());
            if(!road&&!VillageInfrastructurePlanner.natural(s))continue;
            boolean gate=prior==null?(road||dx==0||dz==0):infra.cell(prior).kind().gate();
            // Never seal a previously built street or place a wall into a structure.
            int height=gate?1:2;
            var column=new ArrayList<VillageInfrastructureData.Task>();
            for(int y=1;y<=height;y++){
                BlockPos p=base.above(y);
                Kind kind=gate?(Math.abs(dz)==r?Kind.GATE_NS:Kind.GATE_EW):Kind.WALL;
                var old=infra.cell(p);
                if(old!=null&&old.settlement()==start.toLong()&&old.kind()==kind&&kind.matches(l.getBlockState(p)))continue;
                if(!VillageInfrastructurePlanner.safe(l,d,infra,start,p)||!l.isEmptyBlock(p)){column.clear();break;}
                column.add(VillageInfrastructurePlanner.task(l,p,kind));
            }
            if(tasks.size()+column.size()>24)return infra.enqueue(start,tasks);
            tasks.addAll(column);
        }
        return infra.enqueue(start,tasks);
    }
    /** Fail closed: every column of the requested ring must exist before civilian expansion. */
    static boolean ringReady(ServerLevel l, VillageDevelopmentData d, ChunkPos start){
        if(!d.wallEligible(start))return true;
        int r=VillagePhaseVPolicy.defenseRadius(d.population(start));
        int cx=start.getMinBlockX()+8,cz=start.getMinBlockZ()+8;
        var infra=VillageInfrastructureData.get(l);
        var columns=new HashMap<Long,BlockPos>();
        for(var e:infra.cells(start)){
            var k=e.getValue().kind();if(k!=Kind.WALL&&!k.gate())continue;
            var p=BlockPos.of(e.getKey());
            if(!l.hasChunkAt(p)||!k.matches(l.getBlockState(p)))continue;
            columns.merge(new BlockPos(p.getX(),0,p.getZ()).asLong(),p,(a,b)->a.getY()<=b.getY()?a:b);
        }
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            if(Math.abs(x)!=r&&Math.abs(z)!=r)continue;
            var p=columns.get(new BlockPos(cx+x,0,cz+z).asLong());
            if(p==null)return false;
            var k=infra.cell(p).kind();
            if(!k.gate()){
                var upper=infra.cell(p.above());
                if(upper==null||upper.kind()!=Kind.WALL||!Kind.WALL.matches(l.getBlockState(p.above())))return false;
            }
        }
        return true;
    }
    @SubscribeEvent public static void gates(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel l)||l.getGameTime()%40!=0||!l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING))return;
        var d=VillageDevelopmentData.get(l);var infra=VillageInfrastructureData.get(l);
        for(long key:d.settlementKeys())for(var entry:infra.cells(new ChunkPos(key))){
            if(!entry.getValue().kind().gate())continue;
            var p=BlockPos.of(entry.getKey());if(!l.hasChunkAt(p)||infra.protectedAt(p))continue;
            var s=l.getBlockState(p);if(!entry.getValue().kind().matches(s)||s.getValue(FenceGateBlock.POWERED))continue;
            boolean danger=l.getRaidAt(p)!=null||!l.getEntitiesOfClass(Monster.class,new AABB(p).inflate(8),Monster::isAlive).isEmpty();
            boolean nearby=!l.getEntitiesOfClass(PathfinderMob.class,new AABB(p).inflate(3),v->v.isAlive()&&(v instanceof Villager||v.getPersistentData().contains("OurMagicBarracks"))).isEmpty();
            boolean open=!danger&&nearby;
            if(s.getValue(FenceGateBlock.OPEN)!=open&&(open||l.getEntities(null,new AABB(p)).isEmpty()))
                l.setBlockAndUpdate(p,s.setValue(FenceGateBlock.OPEN,open));
        }
    }
}
