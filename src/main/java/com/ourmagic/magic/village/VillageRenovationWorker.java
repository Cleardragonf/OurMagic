package com.ourmagic.magic.village;

import java.util.*;
import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Level-thread round-robin scheduling; only one elected worker can advance a renovation. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageRenovationWorker {
    private VillageRenovationWorker() {}
    private static final int ACTIVE_PER_PASS=4, PREP_PER_PASS=2, EXCLUSION_PER_PASS=8;
    private static final WeakHashMap<ServerLevel,State> STATES=new WeakHashMap<>();
    private record Lease(long origin,UUID builder) {}
    private record Attempt(long origin,long time) {}
    private static final class State {
        final Map<Long,Lease> leases=new HashMap<>();
        final Map<Long,Attempt> attempts=new HashMap<>();
        final Map<Long,Attempt> prepAttempts=new HashMap<>();
        int activeCursor,prepCursor,exclusionCursor;
    }
    private static State state(ServerLevel level) { return STATES.computeIfAbsent(level,k->new State()); }
    private static boolean builder(Villager v) {
        return v.isAlive()&&!v.isBaby()&&v.getVillagerData().getProfession()==ModVillagers.BUILDER.get()
            &&v.getPersistentData().contains(VillageWorkerOrders.SETTLEMENT);
    }
    private static boolean eligible(ServerLevel level,Villager v,long key) {
        return builder(v)&&v.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT)==key
            &&VillageWorkerOrders.current(v,level.getGameTime())==VillageDevelopmentData.Work.BUILD
            &&level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
            &&VillageRenovationNavigation.safe(level,v);
    }
    private static Villager elected(ServerLevel level,State runtime,long key,long origin) {
        var lease=runtime.leases.get(key);
        if(lease==null||lease.origin()!=origin)return null;
        return level.getEntity(lease.builder()) instanceof Villager v&&eligible(level,v,key)?v:null;
    }
    private static Villager select(ServerLevel level,State runtime,long key,long origin,List<Villager> candidates) {
        Villager current=elected(level,runtime,key,origin);
        boolean stuck=current!=null&&VillageRenovationNavigation.workStalled(level,current);
        if(current!=null&&!stuck)return current;
        BlockPos p=BlockPos.of(origin);
        Villager next=candidates.stream().filter(v->v!=current&&eligible(level,v,key))
            .min(Comparator.comparingDouble((Villager v)->v.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5))
                .thenComparing(Villager::getUUID)).orElse(current);
        if(next!=null) {
            if(current!=null&&next!=current)VillageRenovationNavigation.clearWork(level,current);
            runtime.leases.put(key,new Lease(origin,next.getUUID()));
        } else runtime.leases.remove(key);
        return next;
    }
    /** Let the level scheduler attempt an available renovation before ordinary construction starts.
     * A failed preparation opens a bounded fallback window for ordinary housing projects. */
    static boolean deferNewBuild(ServerLevel level,ChunkPos start) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start))return false;
        if(data.renovation(start)!=null)return true;
        if(data.activeBuild(start)!=null||data.housingShortage(start)==0||data.preferredHousingUpgrade(start).isEmpty())return false;
        var attempted=state(level).prepAttempts.get(start.toLong());
        long now=level.getGameTime(),origin=data.preferredHousingUpgrade(start).orElseThrow().origin();
        return attempted==null||attempted.origin()!=origin||now<attempted.time()||now-attempted.time()>=1200;
    }
    private static int fingerprint(ServerLevel level,ChunkPos start,long origin) {
        var journal=VillageResidentAssignments.get(level);int hash=1;
        for(var a:journal.forProject(start,BlockPos.of(origin))) {
            hash=31*hash+a.resident().hashCode();
            hash=31*hash+Long.hashCode(a.originalHome().asLong());hash=31*hash+Long.hashCode(a.temporaryHome().asLong());
            hash=31*hash+a.stage().ordinal();hash=31*hash+Long.hashCode(journal.destination(a.resident()).map(BlockPos::asLong).orElse(0L));
        }
        return hash;
    }
    private static VillageRenovationHealth.Status waitingReason(ServerLevel level,VillageDevelopmentData data,
            ChunkPos start,VillageDevelopmentData.Renovation r,List<Villager> builders) {
        if(!VillageRenovationPlan.loadedSite(level,r.upgrade()))return VillageRenovationHealth.Status.SITE_UNLOADED;
        var site=VillageResidentRelocation.footprint(r.upgrade());
        if(data.activeBuild(start)!=null||!data.renovationPlanMatches(start)||VillageRenovationRecovery.conflictingSite(data,start,site))
            return VillageRenovationHealth.Status.PROJECT_CONFLICT;
        if(!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)||level.getRaidAt(BlockPos.of(r.upgrade().origin()))!=null
                ||!level.getEntitiesOfClass(Monster.class,site.inflate(8),Monster::isAlive).isEmpty())return VillageRenovationHealth.Status.DANGER;
        if(builders.stream().anyMatch(v->{
            var order=VillageWorkerOrders.current(v,level.getGameTime());
            return order==VillageDevelopmentData.Work.HARVEST_WOOD||order==VillageDevelopmentData.Work.MINE_STONE
                ||order==VillageDevelopmentData.Work.REQUEST_SUPPLIES;
        }))return VillageRenovationHealth.Status.WAITING_FOR_SUPPLIES;
        return VillageRenovationHealth.Status.WAITING_FOR_BUILDER;
    }
    private static boolean residentStalled(ServerLevel level,ChunkPos start,long origin) {
        var journal=VillageResidentAssignments.get(level);
        for(var a:journal.forProject(start,BlockPos.of(origin))) {
            if(!(level.getEntity(a.resident()) instanceof Villager v))continue;
            if(VillageRenovationNavigation.stalled(level,v,VillageRenovationNavigation.Mode.RELOCATE,a.temporaryHome())
                    ||journal.destination(a.resident()).filter(p->VillageRenovationNavigation.stalled(level,v,
                        VillageRenovationNavigation.Mode.RETURN,p)).isPresent())return true;
        }
        return false;
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)||level.getGameTime()%10!=0)return;
        var data=VillageDevelopmentData.get(level);var runtime=state(level);long now=level.getGameTime();
        var keys=data.settlementKeys();
        var active=data.activeRenovationKeys();
        var activeSet=new HashSet<Long>(active);
        runtime.leases.keySet().removeIf(k->!activeSet.contains(k));
        runtime.attempts.keySet().removeIf(k->!activeSet.contains(k));
        // Exclusion remains active while workers are absent, gathering supplies, or asleep.
        int exclusionCount=Math.min(EXCLUSION_PER_PASS,active.size());
        for(int i=0;i<exclusionCount;i++) {
            long key=active.get(Math.floorMod(runtime.exclusionCursor++,active.size()));
            var start=new ChunkPos(key);var r=data.renovation(start);
            VillageConstructionExclusion.evacuate(level,start,elected(level,runtime,key,r.upgrade().origin()));
        }
        if(now%20!=0)return;
        var prep=keys.stream().filter(k->{
            var start=new ChunkPos(k);
            return data.renovation(start)==null&&data.activeBuild(start)==null&&data.housingShortage(start)>0
                &&data.preferredHousingUpgrade(start).isPresent();
        }).sorted().toList();
        if(active.isEmpty()&&prep.isEmpty())return;
        var grouped=new HashMap<Long,List<Villager>>();
        // One loaded-entity scan per scheduling pass, instead of each individual builder competing.
        for(var entity:level.getAllEntities())if(entity instanceof Villager v&&builder(v))
            grouped.computeIfAbsent(v.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT),k->new ArrayList<>()).add(v);
        var health=VillageRenovationHealth.get(level);
        int activeCount=Math.min(ACTIVE_PER_PASS,active.size());
        for(int i=0;i<activeCount;i++) {
            long key=active.get(Math.floorMod(runtime.activeCursor++,active.size()));var start=new ChunkPos(key);
            var r=data.renovation(start);if(r==null)continue;long origin=r.upgrade().origin();
            var last=runtime.attempts.get(key);
            if(last!=null&&last.origin()==origin&&now>=last.time()
                    &&now-last.time()<health.retryDelay(start,origin,now))continue;
            runtime.attempts.put(key,new Attempt(origin,now));
            var candidates=grouped.getOrDefault(key,List.of());
            Villager worker=select(level,runtime,key,origin,candidates);
            VillageRenovationHealth.Status status;
            if(worker==null) {
                status=waitingReason(level,data,start,r,candidates);
                VillageRenovationRecovery.maintainWithoutBuilder(level,start);
            } else {
                var result=VillageRenovationCoordinator.step(level,start,worker);
                status=VillageRenovationHealth.Status.valueOf(result.name());
                if(result==VillageRenovationCoordinator.Result.WAITING) {
                    var reason=waitingReason(level,data,start,r,candidates);
                    if(reason==VillageRenovationHealth.Status.SITE_UNLOADED||reason==VillageRenovationHealth.Status.DANGER
                            ||reason==VillageRenovationHealth.Status.PROJECT_CONFLICT)status=reason;
                    else if(VillageRenovationNavigation.workStalled(level,worker))status=VillageRenovationHealth.Status.NAVIGATION_BLOCKED;
                }
            }
            if((status==VillageRenovationHealth.Status.WAITING||status==VillageRenovationHealth.Status.RELOCATING
                    ||status==VillageRenovationHealth.Status.INSPECTION)&&residentStalled(level,start,origin))
                status=VillageRenovationHealth.Status.NAVIGATION_BLOCKED;
            var after=data.renovation(start);
            if(after==null) {
                status=data.residences(start).get(origin)==r.upgrade().target()
                    ?VillageRenovationHealth.Status.COMPLETED:VillageRenovationHealth.Status.CANCELLED;
                if(worker!=null)VillageRenovationNavigation.clearWork(level,worker);
                runtime.leases.remove(key);runtime.attempts.remove(key);
            }
            health.observe(start,origin,after==null?r.step():after.step(),fingerprint(level,start,origin),now,status);
        }
        int prepCount=Math.min(PREP_PER_PASS,prep.size());
        for(int i=0;i<prepCount;i++) {
            long key=prep.get(Math.floorMod(runtime.prepCursor++,prep.size()));var start=new ChunkPos(key);
            var last=runtime.prepAttempts.get(key);
            var candidate=data.preferredHousingUpgrade(start);
            if(candidate.isPresent()&&last!=null&&last.origin()==candidate.get().origin()&&now>=last.time()&&now-last.time()<100)continue;
            if(candidate.isEmpty()||data.activeBuild(start)!=null||data.renovation(start)!=null)continue;
            BlockPos p=BlockPos.of(candidate.get().origin());
            var worker=grouped.getOrDefault(key,List.of()).stream().filter(v->eligible(level,v,key))
                .min(Comparator.comparingDouble((Villager v)->v.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5))
                    .thenComparing(Villager::getUUID)).orElse(null);
            if(worker==null)continue;
            runtime.prepAttempts.put(key,new Attempt(candidate.get().origin(),now));
            var result=VillageRenovationInitialization.prepare(level,start);
            if(result==VillageRenovationInitialization.Result.PREPARED) {
                runtime.leases.put(key,new Lease(candidate.get().origin(),worker.getUUID()));runtime.prepAttempts.remove(key);
            } else if(result==VillageRenovationInitialization.Result.NEEDS_ACCOMMODATION)
                VillageEmergencyAccommodation.buildOne(level,start,candidate.get(),worker);
        }
    }
}
