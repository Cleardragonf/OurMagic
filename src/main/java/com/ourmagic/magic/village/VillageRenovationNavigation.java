package com.ourmagic.magic.village;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bounded, cooperative path retries. No teleporting, block clearing or forced chunk tickets. */
final class VillageRenovationNavigation {
    private VillageRenovationNavigation() {}
    enum Mode { RELOCATE, RETURN, WORK, EXCLUDE }
    enum Result { MOVING, WAITING, BLOCKED }
    private static final int PATHS_PER_LEVEL_TICK=16, PATHS_PER_REQUEST=3;
    private static final WeakHashMap<ServerLevel,State> STATES=new WeakHashMap<>();
    private static final class State {
        final Map<UUID,Attempt> attempts=new HashMap<>();
        long tick=Long.MIN_VALUE;
        int spent;
    }
    private static final class Attempt {
        final Mode mode;
        final BlockPos target;
        Vec3 lastPosition;
        long lastMotion,lastSeen,nextAttempt,firstFailure=-1;
        int failures,cursor;
        BlockPos goal;
        Attempt(Mode mode,BlockPos target,Villager v,long now) {
            this.mode=mode;this.target=target.immutable();lastPosition=v.position();lastMotion=lastSeen=now;nextAttempt=now;
        }
    }
    private static State state(ServerLevel level) {
        var s=STATES.computeIfAbsent(level,k->new State());
        long now=level.getGameTime();
        if(s.tick!=now) {
            s.tick=now;s.spent=0;
            if(now%200==0)s.attempts.entrySet().removeIf(e->now-e.getValue().lastSeen>1200);
        }
        return s;
    }
    static boolean safe(ServerLevel level,Villager v) {
        return v.isAlive()&&!v.isTrading()&&!v.isSleeping()&&level.getRaidAt(v.blockPosition())==null
            &&level.getEntitiesOfClass(Monster.class,v.getBoundingBox().inflate(8),Monster::isAlive).isEmpty();
    }
    static boolean standing(ServerLevel level,BlockPos p) {
        return level.hasChunkAt(p)&&!level.isOutsideBuildHeight(p.below())&&!level.isOutsideBuildHeight(p.above())
            &&level.getWorldBorder().isWithinBounds(p)&&level.getBlockState(p).getFluidState().isEmpty()
            &&level.getBlockState(p).getCollisionShape(level,p).isEmpty()
            &&level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty()
            &&level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP);
    }
    private static boolean ownsWalk(Villager v,BlockPos goal) {
        return goal!=null&&v.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
            .map(w->goal.equals(w.getTarget().currentBlockPosition())).orElse(false);
    }
    static void clear(ServerLevel level,Villager v) {
        var a=state(level).attempts.remove(v.getUUID());
        if(a==null||a.goal==null)return;
        if(ownsWalk(v,a.goal))v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        var path=v.getNavigation().getPath();
        if(path!=null&&a.goal.equals(path.getTarget()))v.getNavigation().stop();
    }
    static void clear(ServerLevel level,Villager v,Mode mode,BlockPos target) {
        var current=state(level).attempts.get(v.getUUID());
        if(current!=null&&current.mode==mode&&current.target.equals(target))clear(level,v);
    }
    static void clearWork(ServerLevel level,Villager v) {
        var current=state(level).attempts.get(v.getUUID());
        if(current!=null&&current.mode==Mode.WORK)clear(level,v);
    }
    static boolean workStalled(ServerLevel level,Villager v) {
        var current=state(level).attempts.get(v.getUUID());
        return current!=null&&current.mode==Mode.WORK&&stalled(level,v,current.mode,current.target);
    }
    static boolean stalled(ServerLevel level,Villager v,Mode mode,BlockPos target) {
        var a=state(level).attempts.get(v.getUUID());
        return a!=null&&a.mode==mode&&a.target.equals(target)&&a.failures>=4&&a.firstFailure>=0
            &&level.getGameTime()-a.firstFailure>=400;
    }
    private static List<BlockPos> candidates(ServerLevel level,Villager v,BlockPos target,Mode mode,Predicate<BlockPos> allowed) {
        int radius=mode==Mode.WORK?4:mode==Mode.EXCLUDE?2:2;
        int vertical=mode==Mode.WORK?3:1;
        double max=mode==Mode.WORK?25:mode==Mode.EXCLUDE?6:8;
        var result=new ArrayList<BlockPos>();
        for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++)for(int dy=-vertical;dy<=vertical;dy++) {
            BlockPos p=target.offset(dx,dy,dz);
            if(p.distSqr(target)>max||!allowed.test(p)||!standing(level,p))continue;
            result.add(p);
        }
        result.sort(Comparator.comparingDouble((BlockPos p)->p.distSqr(target))
            .thenComparingDouble(p->v.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)).thenComparingLong(BlockPos::asLong));
        return result;
    }
    private static boolean loadedPath(ServerLevel level,net.minecraft.world.level.pathfinder.Path path) {
        for(int i=0;i<path.getNodeCount();i++)if(!level.hasChunkAt(path.getNode(i).asBlockPos()))return false;
        return true;
    }
    /** An evacuation route may begin inside the site, but may not re-enter after leaving it. */
    private static boolean respectsExclusion(Villager v,net.minecraft.world.level.pathfinder.Path path,Predicate<BlockPos> allowed) {
        boolean outside=allowed.test(v.blockPosition());
        for(int i=0;i<path.getNodeCount();i++) {
            boolean permitted=allowed.test(path.getNode(i).asBlockPos());
            if(outside&&!permitted)return false;
            if(permitted)outside=true;
        }
        return outside;
    }
    private static boolean reachablePath(ServerLevel level,Villager v,BlockPos goal,Mode mode,Predicate<BlockPos> allowed) {
        if(v.blockPosition().equals(goal))return true;
        var path=v.getNavigation().createPath(goal,0);
        return path!=null&&path.canReach()&&loadedPath(level,path)
            &&(mode!=Mode.RELOCATE&&mode!=Mode.EXCLUDE||respectsExclusion(v,path,allowed));
    }
    /** Read-only, bounded route probe before a HOME ticket is moved. */
    static boolean verifyHomeRoute(ServerLevel level,Villager v,BlockPos target,Mode mode,Predicate<BlockPos> allowed) {
        if(v.level()!=level||!safe(level,v)||!level.hasChunkAt(target))return false;
        var s=state(level);long now=level.getGameTime();
        var a=s.attempts.get(v.getUUID());
        if(a==null||a.mode!=mode||!a.target.equals(target)) {
            clear(level,v);a=new Attempt(mode,target,v,now);s.attempts.put(v.getUUID(),a);
        }
        a.lastSeen=now;
        if(now<a.nextAttempt||s.spent>=PATHS_PER_LEVEL_TICK)return false;
        var options=candidates(level,v,target,mode,allowed);int tested=0;
        while(!options.isEmpty()&&tested<Math.min(PATHS_PER_REQUEST,options.size())&&s.spent<PATHS_PER_LEVEL_TICK) {
            BlockPos goal=options.get(Math.floorMod(a.cursor++,options.size()));tested++;s.spent++;
            if(reachablePath(level,v,goal,mode,allowed)) {
                a.failures=0;a.firstFailure=-1;a.lastMotion=now;a.nextAttempt=now;return true;
            }
        }
        if(tested==0&&!options.isEmpty())return false;
        a.failures++;if(a.firstFailure<0)a.firstFailure=now;
        a.nextAttempt=now+Math.min(200,20L*(1+a.failures));return false;
    }
    /** Test an alternative without replacing the previous target or its failure history. */
    static boolean reachableAlternative(ServerLevel level,Villager v,BlockPos target,Mode mode,Predicate<BlockPos> allowed) {
        if(v.level()!=level||!safe(level,v)||!level.hasChunkAt(target))return false;
        var s=state(level);if(s.spent>=PATHS_PER_LEVEL_TICK)return false;
        var options=candidates(level,v,target,mode,allowed);
        if(options.isEmpty())return false;
        int cursor=Math.floorMod((int)(level.getGameTime()/200)+v.getUUID().hashCode(),options.size());
        for(int i=0;i<Math.min(PATHS_PER_REQUEST,options.size())&&s.spent<PATHS_PER_LEVEL_TICK;i++) {
            s.spent++;BlockPos p=options.get((cursor+i)%options.size());
            if(reachablePath(level,v,p,mode,allowed))return true;
        }
        return false;
    }
    static Result move(ServerLevel level,Villager v,BlockPos target,Mode mode,Predicate<BlockPos> allowed) {
        if(v.level()!=level||!safe(level,v)||!level.hasChunkAt(target))return Result.WAITING;
        var s=state(level);long now=level.getGameTime();
        var a=s.attempts.get(v.getUUID());
        if(a==null||a.mode!=mode||!a.target.equals(target)) {
            clear(level,v);a=new Attempt(mode,target,v,now);s.attempts.put(v.getUUID(),a);
        }
        a.lastSeen=now;
        var path=v.getNavigation().getPath();
        boolean matching=path!=null&&!path.isDone()&&a.goal!=null&&a.goal.equals(path.getTarget())&&allowed.test(a.goal);
        if(matching&&v.position().distanceToSqr(a.lastPosition)>.25) {
            a.lastPosition=v.position();a.lastMotion=now;a.failures=0;a.firstFailure=-1;
        }
        if(matching&&now-a.lastMotion<100)return Result.MOVING;
        if(now<a.nextAttempt||s.spent>=PATHS_PER_LEVEL_TICK)return Result.WAITING;
        if(a.goal!=null&&v.position().distanceToSqr(a.lastPosition)>.25) {
            a.lastPosition=v.position();a.lastMotion=now;
        }
        if(a.goal!=null&&now-a.lastMotion>=100) {a.failures++;if(a.firstFailure<0)a.firstFailure=now;}
        if(matching||ownsWalk(v,a.goal)) {
            if(ownsWalk(v,a.goal)) {
                v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                v.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            }
            if(matching)v.getNavigation().stop();
        }
        var options=candidates(level,v,target,mode,allowed);
        int tested=0;
        while(!options.isEmpty()&&tested<Math.min(PATHS_PER_REQUEST,options.size())&&s.spent<PATHS_PER_LEVEL_TICK) {
            BlockPos goal=options.get(Math.floorMod(a.cursor++,options.size()));
            tested++;s.spent++;
            var candidate=v.getNavigation().createPath(goal,0);
            if(candidate==null||!candidate.canReach()||!loadedPath(level,candidate))continue;
            if((mode==Mode.EXCLUDE||mode==Mode.RELOCATE)&&!respectsExclusion(v,candidate,allowed))continue;
            if(!v.getNavigation().moveTo(candidate,.6))continue;
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(goal,.6F,1));
            a.goal=goal;a.lastPosition=v.position();a.lastMotion=now;a.nextAttempt=now+40;
            return Result.MOVING;
        }
        if(tested==0&&!options.isEmpty())return Result.WAITING;
        a.failures++;if(a.firstFailure<0)a.firstFailure=now;
        a.goal=null;a.nextAttempt=now+Math.min(200,20L*(1+a.failures));
        return Result.BLOCKED;
    }
    static boolean routeEnters(Villager resident,AABB site) {
        if(resident.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                .map(t->site.intersects(new AABB(t.getTarget().currentBlockPosition()))).orElse(false))return true;
        var path=resident.getNavigation().getPath();
        if(path==null||path.isDone())return false;
        if(site.intersects(new AABB(path.getTarget())))return true;
        for(int i=path.getNextNodeIndex();i<Math.min(path.getNodeCount(),path.getNextNodeIndex()+8);i++)
            if(site.intersects(new AABB(path.getNode(i).asBlockPos())))return true;
        return false;
    }
}
