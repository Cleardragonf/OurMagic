package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/** Combat retains higher priority; registered guards patrol reachable built roads and gates. */
public final class VillagePatrolGoal extends Goal {
    private final PathfinderMob guard;
    private Path path;
    private long next;
    private boolean defending;
    public VillagePatrolGoal(PathfinderMob guard){this.guard=guard;setFlags(EnumSet.of(Flag.MOVE));}
    @Override public boolean canUse(){
        if(!(guard.level() instanceof ServerLevel l)||guard.getTarget()!=null||l.getGameTime()<next)return false;
        next=l.getGameTime()+100;
        var start=VillageGuardRoster.patrolSettlement(l,guard);if(start==null)return false;
        defending=l.getRaidAt(guard.getRestrictCenter())!=null || l.getRaidAt(guard.blockPosition())!=null;
        if(defending)next=l.getGameTime()+40;
        var positions=new ArrayList<BlockPos>();
        var gates=new ArrayList<BlockPos>();
        var elevated=new ArrayList<BlockPos>();
        boolean rangedGuard=guard instanceof com.ourmagic.entity.ArcaneRangerEntity || guard instanceof com.ourmagic.entity.SpellwardenEntity;
        for(var e:VillageInfrastructureData.get(l).cells(start)){
            var kind=e.getValue().kind();
            if(defending && rangedGuard && kind.name().equals("WALL")){
                var wall=BlockPos.of(e.getKey());
                var top=wall.above();
                if(l.hasChunkAt(top) && kind.matches(l.getBlockState(wall))
                    && top.getY()>guard.getRestrictCenter().getY()
                    && l.getBlockState(wall).isFaceSturdy(l,wall,net.minecraft.core.Direction.UP)
                    && l.getBlockState(top).getCollisionShape(l,top).isEmpty()
                    && l.getBlockState(top.above()).getCollisionShape(l,top.above()).isEmpty()
                    && guard.isWithinRestriction(top))elevated.add(top);
            }
            if(!kind.road()&&!kind.gate())continue;
            var p=BlockPos.of(e.getKey());if(!l.hasChunkAt(p)||!kind.matches(l.getBlockState(p)))continue;
            var target=kind.road()?p.above():p;
            if(guard.isWithinRestriction(target)&&guard.distanceToSqr(target.getX()+.5,target.getY(),target.getZ()+.5)>16){ positions.add(target); if(kind.gate())gates.add(target); }
        }
        Collections.shuffle(positions);
        if(defending && !gates.isEmpty()){
            boolean ranged=guard instanceof com.ourmagic.entity.ArcaneRangerEntity
                || guard instanceof com.ourmagic.entity.SpellwardenEntity;
            var center=guard.getRestrictCenter();
            var preferred=new ArrayList<BlockPos>();
            if(ranged){
                for(var p:positions){
                    if(gates.contains(p))continue;
                    for(var gate:gates){
                        double d=p.distSqr(gate);
                        if(d>=16 && d<=100 && p.distSqr(center)<gate.distSqr(center)){
                            preferred.add(p);break;
                        }
                    }
                }
            }else preferred.addAll(gates);
            preferred.sort(java.util.Comparator.comparingLong(p -> p.asLong() ^ guard.getUUID().getLeastSignificantBits()));
            if(!preferred.isEmpty()){
                java.util.Collections.rotate(preferred,Math.floorMod(guard.getUUID().hashCode(),preferred.size()));
                positions.removeAll(preferred);
                positions.addAll(0,preferred);
            }
        }
        if(defending && rangedGuard){
            Collections.shuffle(elevated);
            for(int i=0;i<Math.min(4,elevated.size());i++){
                var top=elevated.get(i);
                path=guard.getNavigation().createPath(top,0);
                if(path!=null && path.canReach())return true;
            }
        }
        for(int i=0;i<Math.min(4,positions.size());i++){
            path=guard.getNavigation().createPath(positions.get(i),0);
            if(path!=null&&path.canReach())return true;
        }
        path=null;return false;
    }
    @Override public boolean canContinueToUse(){return guard.getTarget()==null&&!guard.getNavigation().isDone();}
    @Override public void start(){guard.getNavigation().moveTo(path,defending?1.05:.8);}
    @Override public void stop(){guard.getNavigation().stop();path=null;}
}
