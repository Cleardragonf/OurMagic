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

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if(!event.isCanceled() && event.getEntity() instanceof Villager resident
                &&resident.level() instanceof ServerLevel level)
            VillageResidentAssignments.get(level).markDead(resident.getUUID());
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
    private static boolean otherMemory(ServerLevel level,UUID resident,BlockPos p) {
        for(var entity:level.getAllEntities())if(entity instanceof Villager v&&v.isAlive()
                &&!v.getUUID().equals(resident)&&homeIs(level,v,p))return true;
        return false;
    }

    private static boolean usable(ServerLevel level,Villager resident,BlockPos p) {
        return validHome(level,p)&&ticket(level,p,PoiManager.Occupancy.IS_OCCUPIED)
            &&homeIs(level,resident,p)&&!otherMemory(level,resident.getUUID(),p);
    }

    private static Optional<BlockPos> spare(ServerLevel level,ChunkPos start,
            VillageDevelopmentData.HousingUpgrade upgrade,UUID resident) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        AABB site=VillageResidentRelocation.footprint(upgrade).inflate(1);
        var reservations=VillageAccommodationReservations.get(level);
        var journal=VillageResidentAssignments.get(level);
        var used=new HashSet<BlockPos>();
        for(var a:journal.all()) {
            used.add(a.temporaryHome());
            journal.destination(a.resident()).ifPresent(used::add);
        }
        return VillageRenovationAccommodation.survey(level,start,upgrade).spareHomes().stream()
            .filter(p->!site.intersects(new AABB(p))&&!used.contains(p))
            .filter(p->reservations.available(p)||reservations.reserved(start,origin).contains(p))
            .filter(p->validHome(level,p)&&ticket(level,p,PoiManager.Occupancy.HAS_SPACE)
                    &&!otherMemory(level,resident,p)).findFirst();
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
        if(!level.hasChunkAt(old))return false;
        boolean returning=stage==VillageResidentAssignments.Stage.RETURNING||stage==VillageResidentAssignments.Stage.RETURNED;
        if(destination.isPresent()) {
            BlockPos dest=destination.get();
            if(!level.hasChunkAt(dest))return false;
            if(usable(level,resident,dest))return true; // includes transfer committed before journal advance
            if(stage==VillageResidentAssignments.Stage.CLEARED
                    &&(!validHome(level,dest)||!ticket(level,dest,PoiManager.Occupancy.HAS_SPACE)
                        ||otherMemory(level,a.resident(),dest)))journal.clearUnclaimedDestination(a.resident());
        }
        if(!returning&&usable(level,resident,old))
            return reservations.adopt(start,a.origin(),old);
        if(stage==VillageResidentAssignments.Stage.RESERVED&&usable(level,resident,a.originalHome())
                &&validHome(level,old)&&ticket(level,old,PoiManager.Occupancy.HAS_SPACE)
                &&!otherMemory(level,a.resident(),old))
            return reservations.adopt(start,a.origin(),old);

        // If vanilla already found housing outside the project, preserve it rather than take another ticket.
        AABB site=VillageResidentRelocation.footprint(upgrade).inflate(1);
        if(current!=null&&!current.equals(old)&&!current.equals(a.originalHome())
                &&!site.intersects(new AABB(current))&&usable(level,resident,current)
                &&journal.all().stream().noneMatch(b->!b.resident().equals(a.resident())
                    &&(b.temporaryHome().equals(current)||journal.destination(b.resident()).filter(current::equals).isPresent()))) {
            if(!reservations.adopt(start,a.origin(),current))return false;
            if(!journal.replaceTemporary(a.resident(),current,VillageResidentAssignments.Stage.RELOCATING))return false;
            reservations.releaseBed(start,a.origin(),old);
            return true;
        }
        boolean original=stage==VillageResidentAssignments.Stage.RESERVED&&usable(level,resident,a.originalHome());
        // Do not move a resident from a different live HOME or an unknown claim in the site.
        if(!original&&current!=null&&!current.equals(old)&&!destination.filter(current::equals).isPresent()
                &&!current.equals(a.originalHome()))return false;
        if(resident.isTrading())return false;
        var replacement=spare(level,start,upgrade,a.resident());
        if(replacement.isEmpty()) {
            VillageEmergencyAccommodation.buildOne(level,start,upgrade,builder);
            return false;
        }
        BlockPos target=replacement.get();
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
        if(r==null||!data.renovationPlanMatches(start)||!VillageRenovationPlan.loadedSite(level,r.upgrade()))return false;
        var upgrade=r.upgrade();BlockPos origin=BlockPos.of(upgrade.origin());
        var site=VillageResidentRelocation.footprint(upgrade);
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
        for(var a:assignments) {
            var entity=level.getEntity(a.resident());
            if(entity instanceof Villager v&&v.isAlive())journal.clearDeath(a.resident());
            else if(journal.isConfirmedDead(a.resident())) {
                // Vanilla owns death-time POI release. Never release a possibly re-claimed ticket here.
                reservations.releaseBed(start,origin,a.temporaryHome());
                journal.removeDead(a.resident());
            }
        }
        assignments=journal.forProject(start,origin);
        // Safe cancellation only if census is fresh, no block/furniture operation began and no resident moved.
        long observed=data.observedAt(start);
        if(!data.renovationStarted(start)&&r.step()==0&&observed>=0&&level.getGameTime()>=observed
                &&level.getGameTime()-observed<=1200&&data.housingShortage(start)==0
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
                var replacement=spare(level,start,upgrade,resident.getUUID());
                if(replacement.isEmpty()) {
                    VillageEmergencyAccommodation.buildOne(level,start,upgrade,builder);return false;
                }
                if(!reservations.reserveAdditional(level,start,origin,replacement.get())
                        ||!journal.assign(start,origin,resident.getUUID(),home.get().pos(),replacement.get()))return false;
            }
        }
        boolean ready=true;
        for(var a:journal.forProject(start,origin)) {
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive()) {
                ready=false;continue; // no timeouts for unloaded or missing residents
            }
            if(!repair(level,start,upgrade,a,resident,builder))return false;
        }
        // Retire unused mod-only reservations after all known residents are reconciled.
        if(ready) {
            var used=new HashSet<BlockPos>();
            for(var a:journal.forProject(start,origin))used.add(a.temporaryHome());
            for(BlockPos p:reservations.reserved(start,origin))if(!used.contains(p))reservations.releaseBed(start,origin,p);
        }
        return ready;
    }

    /** Independent of builder presence: reconcile mod-only leftovers after a committed finish/cancel. */
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel level)||level.getGameTime()%200!=0)return;
        var data=VillageDevelopmentData.get(level);
        var journal=VillageResidentAssignments.get(level);
        var reservations=VillageAccommodationReservations.get(level);
        var projects=new HashSet<VillageAccommodationReservations.Project>(reservations.projects());
        for(var a:journal.all())projects.add(new VillageAccommodationReservations.Project(a.settlement(),a.origin().asLong()));
        for(var project:projects) {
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
    }
}
