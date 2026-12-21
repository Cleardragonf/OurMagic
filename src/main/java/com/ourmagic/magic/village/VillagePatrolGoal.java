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
    public VillagePatrolGoal(PathfinderMob guard){this.guard=guard;setFlags(EnumSet.of(Flag.MOVE));}
    @Override public boolean canUse(){
        if(!(guard.level() instanceof ServerLevel l)||guard.getTarget()!=null||l.getGameTime()<next)return false;
        next=l.getGameTime()+100;
        var start=VillageGuardRoster.patrolSettlement(l,guard);if(start==null)return false;
        var positions=new ArrayList<BlockPos>();
        for(var e:VillageInfrastructureData.get(l).cells(start)){
            var kind=e.getValue().kind();if(!kind.road()&&!kind.gate())continue;
            var p=BlockPos.of(e.getKey());if(!l.hasChunkAt(p)||!kind.matches(l.getBlockState(p)))continue;
            var target=kind.road()?p.above():p;
            if(guard.isWithinRestriction(target)&&guard.distanceToSqr(target.getX()+.5,target.getY(),target.getZ()+.5)>16)positions.add(target);
        }
        Collections.shuffle(positions);
        for(int i=0;i<Math.min(4,positions.size());i++){
            path=guard.getNavigation().createPath(positions.get(i),0);
            if(path!=null&&path.canReach())return true;
        }
        path=null;return false;
    }
    @Override public boolean canContinueToUse(){return guard.getTarget()==null&&!guard.getNavigation().isDone();}
    @Override public void start(){guard.getNavigation().moveTo(path,.8);}
    @Override public void stop(){guard.getNavigation().stop();path=null;}
}
