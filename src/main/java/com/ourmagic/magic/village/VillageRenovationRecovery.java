package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reconcile saved project, journal and vanilla HOME state; never infer death or a free ticket from absence. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageRenovationRecovery {
    private VillageRenovationRecovery() {}
    private static final WeakHashMap<ServerLevel,Integer> ORPHAN_CURSOR=new WeakHashMap<>();

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if(!event.isCanceled() && event.getEntity() instanceof Villager resident
                &&resident.level() instanceof ServerLevel level)
            VillageResidentAssignments.get(level).markDead(resident.getUUID());
    }

    static boolean conflictingSite(VillageDevelopmentData data,ChunkPos start,AABB site) {
        return data.constructionConflict(start,site);
    }
    static boolean inActiveSite(VillageDevelopmentData data,BlockPos p) {
        return data.inActiveConstruction(p);
    }
    static boolean validHome(ServerLevel level,BlockPos p) {
        if(!level.hasChunkAt(p)||!level.getWorldBorder().isWithinBounds(p))return false;
        var head=level.getBlockState(p);
        if(!(head.getBlock() instanceof BedBlock)||head.getValue(BedBlock.PART)!=BedPart.HEAD)return false;
        var direction=head.getValue(BedBlock.FACING);
        BlockPos foot=p.relative(direction.getOpposite());
        if(!level.hasChunkAt(foot))return false;
        var state=level.getBlockState(foot);
        return state.getBlock()==head.getBlock()&&state.getValue(BedBlock.PART)==BedPart.FOOT
            &&state.getValue(BedBlock.FACING)==direction&&level.getPoiManager().exists(p,h->h.is(PoiTypes.HOME));
    }

    static boolean ticket(ServerLevel level,BlockPos p,PoiManager.Occupancy occupancy) {
        return level.hasChunkAt(p)&&level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),p,1,occupancy)
            .anyMatch(q->q.getPos().equals(p));
    }
    static boolean homeIs(ServerLevel level,Villager resident,BlockPos p) {
        return resident.getBrain().getMemory(MemoryModuleType.HOME)
            .filter(h->h.dimension().equals(level.dimension())&&h.pos().equals(p)).isPresent();
    }
    static boolean otherMemory(ServerLevel level,UUID resident,BlockPos p) {
        for(var entity:level.getAllEntities())if(entity instanceof Villager v&&v.isAlive()
                &&!v.getUUID().equals(resident)&&homeIs(level,v,p))return true;
        return false;
    }

    static Set<BlockPos> otherHomes(ServerLevel level,UUID resident) {
        var result=new HashSet<BlockPos>();
        for(var entity:level.getAllEntities())if(entity instanceof Villager v&&v.isAlive()&&!v.getUUID().equals(resident))
            v.getBrain().getMemory(MemoryModuleType.HOME).filter(h->h.dimension().equals(level.dimension()))
                .ifPresent(h->result.add(h.pos()));
        return result;
    }
    private static boolean usable(ServerLevel level,Villager resident,BlockPos p) {
        return validHome(level,p)&&ticket(level,p,PoiManager.Occupancy.IS_OCCUPIED)
            &&homeIs(level,resident,p)&&!otherMemory(level,resident.getUUID(),p);
    }

    private static java.util.stream.Stream<BlockPos> spareCandidates(ServerLevel level,ChunkPos start,
            VillageDevelopmentData.HousingUpgrade upgrade,UUID resident) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        AABB site=VillageResidentRelocation.footprint(upgrade).inflate(1);
        var reservations=VillageAccommodationReservations.get(level);
        var journal=VillageResidentAssignments.get(level);
        var otherHomes=otherHomes(level,resident);
        return VillageRenovationAccommodation.survey(level,start,upgrade).spareHomes().stream()
            .filter(p->!site.intersects(new AABB(p))&&!journal.isBedAssigned(p)
                &&!inActiveSite(VillageDevelopmentData.get(level),p))
            .filter(p->reservations.available(p)||reservations.reservedBy(start,origin,p))
            .filter(p->validHome(level,p)&&ticket(level,p,PoiManager.Occupancy.HAS_SPACE)
                    &&!otherHomes.contains(p));
    }

    private static Optional<BlockPos> spare(ServerLevel level,ChunkPos start,
            VillageDevelopmentData.HousingUpgrade upgrade,UUID resident) {
        return spareCandidates(level,start,upgrade,resident).findFirst();
    }
    private static Optional<BlockPos> reachableSpare(ServerLevel level,ChunkPos start,
            VillageDevelopmentData.HousingUpgrade upgrade,Villager resident) {
        var options=spareCandidates(level,start,upgrade,resident.getUUID()).limit(16).toList();
        if(options.isEmpty())return Optional.empty();
        var site=VillageResidentRelocation.footprint(upgrade);
        int cursor=Math.floorMod((int)(level.getGameTime()/200)+resident.getUUID().hashCode(),options.size());
        for(int i=0;i<Math.min(4,options.size());i++) {
            BlockPos p=options.get((cursor+i)%options.size());
            if(VillageRenovationNavigation.reachableAlternative(level,resident,p,VillageRenovationNavigation.Mode.RELOCATE,
                    q->!site.intersects(new AABB(q))))return Optional.of(p);
        }
        return Optional.empty();
    }
    /** Repair a lost or contested temporary bed without stealing an occupied ticket. */
    private static boolean repair(ServerLevel level,ChunkPos start,VillageDevelopmentData.HousingUpgrade upgrade,
            VillageResidentAssignments.Assignment a,Villager resident,Villager builder) {
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        var stage=a.stage();
        var destination=journal.destination(a.resident());
        var home=resident.getBrain().getMemory(MemoryModuleType.HOME);
        if(home.isPresent()&&!home.get().dimension().equals(level.dimension()))return false;
        BlockPos current=home.map(GlobalPos::pos).orElse(null);
        if(current!=null&&!level.hasChunkAt(current))return false;
        BlockPos old=a.temporaryHome();
        boolean returning=stage==VillageResidentAssignments.Stage.RETURNING||stage==VillageResidentAssignments.Stage.RETURNED;
        if(destination.isPresent()) {
            BlockPos dest=destination.get();
            if(!level.hasChunkAt(dest))return false;
            if(usable(level,resident,dest))return true; // includes transfer committed before journal advance
            if(stage==VillageResidentAssignments.Stage.CLEARED
                    &&(!validHome(level,dest)||!ticket(level,dest,PoiManager.Occupancy.HAS_SPACE)
                        ||otherMemory(level,a.resident(),dest)))journal.clearUnclaimedDestination(a.resident());
        }
        if(!level.hasChunkAt(old))return false;
        if(!returning&&usable(level,resident,old)&&reservations.adopt(start,a.origin(),old)) {
            if(stage==VillageResidentAssignments.Stage.RELOCATING&&VillageRenovationNavigation.stalled(level,resident,
                    VillageRenovationNavigation.Mode.RELOCATE,old)) {
                var alternative=reachableSpare(level,start,upgrade,resident);
                if(alternative.isPresent())return transferTemporary(level,start,a,resident,old,alternative.get(),false);
            }
            return true;
        }
        if(stage==VillageResidentAssignments.Stage.RESERVED&&usable(level,resident,a.originalHome())
                &&validHome(level,old)&&ticket(level,old,PoiManager.Occupancy.HAS_SPACE)
                &&!otherMemory(level,a.resident(),old)&&reservations.adopt(start,a.origin(),old)) {
            if(VillageRenovationNavigation.stalled(level,resident,VillageRenovationNavigation.Mode.RELOCATE,old)) {
                var alternative=reachableSpare(level,start,upgrade,resident);
                if(alternative.isPresent())return transferTemporary(level,start,a,resident,a.originalHome(),alternative.get(),true);
            }
            return true;
        }

        // If vanilla already found housing outside the project, preserve it rather than take another ticket.
        AABB site=VillageResidentRelocation.footprint(upgrade).inflate(1);
        if(current!=null&&!current.equals(old)&&!current.equals(a.originalHome())
                &&!site.intersects(new AABB(current))&&!inActiveSite(VillageDevelopmentData.get(level),current)&&usable(level,resident,current)
                &&!journal.isBedAssigned(current)) {
            if(!reservations.adopt(start,a.origin(),current))return false;
            if(!journal.replaceTemporary(a.resident(),current,VillageResidentAssignments.Stage.RELOCATING))return false;
            reservations.releaseBed(start,a.origin(),old);
            return true;
        }
        boolean original=stage==VillageResidentAssignments.Stage.RESERVED&&usable(level,resident,a.originalHome());
        // Do not move a resident from a different live HOME or an unknown claim in the site.
        if(!original&&current!=null&&!current.equals(old)&&!destination.filter(current::equals).isPresent()
                &&!current.equals(a.originalHome()))return false;
        if(!VillageRenovationNavigation.safe(level,resident))return false;
        var replacement=spare(level,start,upgrade,a.resident());
        if(replacement.isEmpty()) {
            VillageEmergencyAccommodation.buildOne(level,start,upgrade,builder);
            return false;
        }
        // When the old HOME is already missing, prefer a demonstrably reachable replacement.
        var reachable=reachableSpare(level,start,upgrade,resident);
        return reachable.isPresent()&&transferTemporary(level,start,a,resident,current,reachable.get(),original);
    }
    private static boolean transferTemporary(ServerLevel level,ChunkPos start,VillageResidentAssignments.Assignment a,
            Villager resident,BlockPos current,BlockPos target,boolean original) {
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        BlockPos old=a.temporaryHome();
        if(!VillageRenovationNavigation.safe(level,resident)||!validHome(level,target)
                ||!ticket(level,target,PoiManager.Occupancy.HAS_SPACE)||otherMemory(level,a.resident(),target)
                ||journal.isBedAssigned(target))return false;
        if(!reservations.reserveAdditional(level,start,a.origin(),target))return false;
        if(original) {
            if(!journal.replaceTemporary(a.resident(),target,VillageResidentAssignments.Stage.RESERVED))return false;
            reservations.releaseBed(start,a.origin(),old);
            return true;
        }
        var poi=level.getPoiManager();
        if(poi.take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(target),target,1).isEmpty())return false;
        // Release only a verified old claim. A destroyed/missing bed has no ticket to release.
        if(current!=null&&validHome(level,current)&&ticket(level,current,PoiManager.Occupancy.IS_OCCUPIED)) {
            if(!usable(level,resident,current)||!poi.release(current)) {
                poi.release(target);return false;
            }
        }
        if(resident.isSleeping())resident.stopSleeping();
        resident.getBrain().setMemory(MemoryModuleType.HOME,GlobalPos.of(level.dimension(),target));
        resident.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        resident.getNavigation().stop();
        if(!journal.replaceTemporary(a.resident(),target,VillageResidentAssignments.Stage.RELOCATING))return false;
        reservations.releaseBed(start,a.origin(),old);
        return true;
    }

    /** Full-site and plan gates apply to construction and furnishing/return alike. */
    public static boolean reconcile(ServerLevel level,ChunkPos start,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        var r=data.renovation(start);
        if(r==null||data.activeBuild(start)!=null||!data.renovationPlanMatches(start)||!VillageRenovationPlan.loadedSite(level,r.upgrade()))return false;
        var upgrade=r.upgrade();BlockPos origin=BlockPos.of(upgrade.origin());
        var site=VillageResidentRelocation.footprint(upgrade);
        if(conflictingSite(data,start,site))return false;
        if(!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)||level.getRaidAt(origin)!=null
                ||!level.getEntitiesOfClass(Monster.class,site.inflate(8),Monster::isAlive).isEmpty())return false;
        var ownership=VillageConstructionOwnership.get(level);
        var changes=VillageRenovationPlan.changes(upgrade);
        // Never advance a saved counter over missing or player-modified completed blocks.
        for(int i=0;i<r.step();i++) {
            var change=changes.get(i);BlockPos p=origin.offset(change.offset());
            var state=level.getBlockState(p);
            boolean furnished=r.step()==changes.size()&&change.replacement().isAir()
                &&state.getBlock() instanceof BedBlock&&ownership.owns(start,p);
            if((!VillageRenovationPlan.sameState(state,change.replacement())&&!furnished)
                    ||(!change.replacement().isAir()&&!ownership.owns(start,p)))return false;
        }
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        var assignments=journal.forProject(start,origin);
        if(!data.renovationRosterKnown(start)) {
            // Legacy projects may adopt the journal only while still preparing, or when a
            // nonempty journal provides evidence of the affected residents.
            if(data.renovationStarted(start)&&assignments.isEmpty())return false;
            var known=new LinkedHashMap<UUID,Long>();
            for(var a:assignments)known.put(a.resident(),a.originalHome().asLong());
            data.initializeRenovationRoster(start,known);
        }
        reconcileDeaths(level,start,origin);
        assignments=journal.forProject(start,origin);
        // Safe cancellation only if census is fresh, no block/furniture operation began and no resident moved.
        long observed=data.observedAt(start);
        if(!data.renovationStarted(start)&&r.step()==0&&observed>=0&&level.getGameTime()>=observed
                &&level.getGameTime()-observed<=1200&&data.housingShortage(start)==0
                &&assignments.size()==data.renovationResidents(start).size()
                &&assignments.stream().allMatch(a->a.stage()==VillageResidentAssignments.Stage.RESERVED
                    &&level.getEntity(a.resident()) instanceof Villager v&&v.isAlive()&&usable(level,v,a.originalHome()))
                &&VillageRenovationPlan.ownedPreflight(level,start,upgrade)
                &&data.cancelUntouchedRenovation(start)) {
            for(var a:assignments)journal.discardReserved(a.resident());
            reservations.release(start,origin);
            return false;
        }
        // Finish interrupted preparation, but never add new residents to a partially demolished site.
        if(!data.renovationStarted(start)&&r.step()==0) {
            for(var resident:VillageRenovationAccommodation.residents(level,upgrade)) {
                if(journal.forResident(resident.getUUID()).isPresent())continue;
                var home=resident.getBrain().getMemory(MemoryModuleType.HOME);
                if(home.isEmpty()||!usable(level,resident,home.get().pos()))return false;
                data.addRenovationResident(start,resident.getUUID(),home.get().pos().asLong());
                var replacement=spare(level,start,upgrade,resident.getUUID());
                if(replacement.isEmpty()) {
                    VillageEmergencyAccommodation.buildOne(level,start,upgrade,builder);return false;
                }
                if(!reservations.reserveAdditional(level,start,origin,replacement.get())
                        ||!journal.assign(start,origin,resident.getUUID(),home.get().pos(),replacement.get()))return false;
            }
        }
        // Cross-file save interruption may lose an assignment after relocation. Recover only
        // a roster member whose exact HOME is still a valid, reserved temporary bed.
        var roster=data.renovationResidents(start);
        for(var entry:roster.entrySet()) {
            var prior=journal.forResident(entry.getKey());
            if(prior.isPresent()) {
                if(prior.get().settlement()!=start.toLong()||!prior.get().origin().equals(origin)
                        ||prior.get().originalHome().asLong()!=entry.getValue())return false;
                continue;
            }
            if(!(level.getEntity(entry.getKey()) instanceof Villager resident)||!resident.isAlive())return false;
            var home=resident.getBrain().getMemory(MemoryModuleType.HOME);
            if(home.isEmpty()||!home.get().dimension().equals(level.dimension()))return false;
            BlockPos p=home.get().pos();
            if(site.inflate(1).intersects(new AABB(p))||!usable(level,resident,p)
                    ||!reservations.reservedBy(start,origin,p)
                    ||!journal.assign(start,origin,resident.getUUID(),BlockPos.of(entry.getValue()),p)
                    ||!journal.advance(resident.getUUID(),VillageResidentAssignments.Stage.RESERVED,VillageResidentAssignments.Stage.RELOCATING))return false;
        }
        var currentAssignments=journal.forProject(start,origin);
        if(currentAssignments.size()!=roster.size())return false;
        boolean ready=true;
        for(var a:currentAssignments) {
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive()) {
                ready=false;continue; // no timeouts for unloaded or missing residents
            }
            if(!repair(level,start,upgrade,a,resident,builder))return false;
        }
        // Retire unused mod-only reservations after all known residents are reconciled.
        if(ready) {
            data.setEmergencyBedNeeded(start,false);
            var used=new HashSet<BlockPos>();
            for(var a:journal.forProject(start,origin))used.add(a.temporaryHome());
            for(BlockPos p:reservations.reserved(start,origin))if(!used.contains(p))reservations.releaseBed(start,origin,p);
        }
        return ready;
    }

    private static void reconcileDeaths(ServerLevel level,ChunkPos start,BlockPos origin) {
        var data=VillageDevelopmentData.get(level);
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        for(var a:journal.forProject(start,origin)) {
            var entity=level.getEntity(a.resident());
            if(entity instanceof Villager v&&v.isAlive())journal.clearDeath(a.resident());
            else if(journal.isConfirmedDead(a.resident())) {
                // Vanilla owns death-time POI release; only mod reservations are removed.
                reservations.releaseBed(start,origin,a.temporaryHome());
                data.forgetRenovationResident(start,a.resident());
                journal.removeDead(a.resident());
            }
        }
    }

    /** Bounded scheduler invokes this while the project has no eligible worker.
     * Complete already-started relocation/return work; never start demolition or place blocks. */
    static void maintainWithoutBuilder(ServerLevel level,ChunkPos start) {
        var data=VillageDevelopmentData.get(level);
        var r=data.renovation(start);
        if(r==null)return;
        var upgrade=r.upgrade();BlockPos origin=BlockPos.of(upgrade.origin());
        if(data.renovationRosterKnown(start))reconcileDeaths(level,start,origin);
        if(data.activeBuild(start)!=null||!data.renovationPlanMatches(start)||!VillageRenovationPlan.loadedSite(level,upgrade))return;
        var site=VillageResidentRelocation.footprint(upgrade);
        if(conflictingSite(data,start,site)||!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                ||level.getRaidAt(origin)!=null||!level.getEntitiesOfClass(Monster.class,site.inflate(8),Monster::isAlive).isEmpty())return;
        if(r.step()==VillageRenovationPlan.changes(upgrade).size()) {
            // Inspection and the same roster/HOME checks still gate final registration.
            if(reconcile(level,start,null))VillageRenovationCompletion.step(level,start,null);
            return;
        }
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        for(var a:journal.forProject(start,origin)) {
            if(a.stage()!=VillageResidentAssignments.Stage.RELOCATING&&a.stage()!=VillageResidentAssignments.Stage.CLEARED)continue;
            if(!(level.getEntity(a.resident()) instanceof Villager v)||!v.isAlive()
                    ||!usable(level,v,a.temporaryHome())||!reservations.adopt(start,origin,a.temporaryHome()))continue;
            if(a.stage()==VillageResidentAssignments.Stage.RELOCATING||site.intersects(v.getBoundingBox()))
                VillageResidentRelocation.step(level,v,a,upgrade);
        }
    }

    /** Independent of builder presence: reconcile mod-only leftovers after a committed finish/cancel. */
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)||level.getGameTime()%200!=0)return;
        var data=VillageDevelopmentData.get(level);
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        var projects=new HashSet<VillageAccommodationReservations.Project>(reservations.projects());
        for(var a:journal.all())projects.add(new VillageAccommodationReservations.Project(a.settlement(),a.origin().asLong()));
        var ordered=projects.stream().sorted(Comparator.comparingLong(VillageAccommodationReservations.Project::settlement)
                .thenComparingLong(VillageAccommodationReservations.Project::origin)).toList();
        int cursor=ORPHAN_CURSOR.getOrDefault(level,0);
        for(int i=0;i<Math.min(16,ordered.size());i++) {
            var project=ordered.get(Math.floorMod(cursor++,ordered.size()));
            var start=new ChunkPos(project.settlement());BlockPos origin=BlockPos.of(project.origin());
            if(!data.contains(start))continue;
            var active=data.renovation(start);
            if(active!=null&&active.upgrade().origin()==project.origin())continue;
            var entries=journal.forProject(start,origin);
            for(var a:entries) {
                if(level.getEntity(a.resident()) instanceof Villager v&&v.isAlive())journal.clearDeath(a.resident());
                else if(journal.isConfirmedDead(a.resident())){journal.removeDead(a.resident());continue;}
                if(a.stage()==VillageResidentAssignments.Stage.RETURNED
                        &&data.residences(start).containsKey(project.origin()))journal.releaseReturned(a.resident());
                else if(a.stage()==VillageResidentAssignments.Stage.RESERVED
                        &&level.getEntity(a.resident()) instanceof Villager v&&v.isAlive()&&usable(level,v,a.originalHome()))
                    journal.discardReserved(a.resident());
            }
            if(journal.forProject(start,origin).isEmpty())reservations.release(start,origin);
        }
        ORPHAN_CURSOR.put(level,cursor);
    }
}
