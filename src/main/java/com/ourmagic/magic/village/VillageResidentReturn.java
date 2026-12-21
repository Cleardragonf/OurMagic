package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ChunkPos;

/** Return helper. Caller must finish structural inspection before invoking. */
public final class VillageResidentReturn {
    private VillageResidentReturn() {}
    public enum Result { WAITING, MOVING, RETURNED, CONFLICT }

    private static boolean valid(ServerLevel level,BlockPos p) {
        if(!level.hasChunkAt(p)||!level.getWorldBorder().isWithinBounds(p))return false;
        var state=level.getBlockState(p);
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART)==BedPart.HEAD
            && level.getPoiManager().exists(p,h->h.is(PoiTypes.HOME));
    }

    /** Switch only to a verified reachable, free return HOME; leave the old ticket intact on failure. */
    static boolean retarget(ServerLevel level,Villager resident,VillageResidentAssignments.Assignment a,
            VillageDevelopmentData.HousingUpgrade upgrade,BlockPos old,BlockPos replacement) {
        var site=VillageResidentRelocation.footprint(upgrade);
        var journal=VillageResidentAssignments.get(level);
        if(resident.level()!=level||!resident.getUUID().equals(a.resident())||!VillageRenovationNavigation.safe(level,resident)
                ||!journal.forResident(a.resident()).filter(a::equals).isPresent()
                ||!journal.destination(a.resident()).filter(old::equals).isPresent()
                ||!site.intersects(new AABB(replacement))||journal.isBedAssigned(replacement)
                ||!VillageAccommodationReservations.get(level).available(replacement)
                ||!VillageRenovationRecovery.validHome(level,replacement)
                ||!VillageRenovationRecovery.ticket(level,replacement,PoiManager.Occupancy.HAS_SPACE)
                ||VillageRenovationRecovery.otherMemory(level,a.resident(),replacement)
                ||!VillageRenovationNavigation.reachableAlternative(level,resident,replacement,VillageRenovationNavigation.Mode.RETURN,
                    p->site.intersects(new AABB(p))))return false;
        if(a.stage()==VillageResidentAssignments.Stage.CLEARED
                &&VillageRenovationRecovery.homeIs(level,resident,a.temporaryHome()))
            return journal.retargetDestination(a.resident(),old,replacement);
        if(a.stage()!=VillageResidentAssignments.Stage.RETURNING||!VillageRenovationRecovery.homeIs(level,resident,old)
                ||!VillageRenovationRecovery.validHome(level,old)
                ||!VillageRenovationRecovery.ticket(level,old,PoiManager.Occupancy.IS_OCCUPIED)
                ||VillageRenovationRecovery.otherMemory(level,a.resident(),old))return false;
        var poi=level.getPoiManager();
        if(poi.take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(replacement),replacement,1).isEmpty())return false;
        if(!journal.retargetDestination(a.resident(),old,replacement)) {poi.release(replacement);return false;}
        if(!poi.release(old)) {
            journal.retargetDestination(a.resident(),replacement,old);poi.release(replacement);return false;
        }
        VillageRenovationNavigation.clear(level,resident,VillageRenovationNavigation.Mode.RETURN,old);
        resident.getBrain().setMemory(MemoryModuleType.HOME,GlobalPos.of(level.dimension(),replacement));
        resident.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        resident.getNavigation().stop();
        return true;
    }

    public static Result step(ServerLevel level,Villager resident,
            VillageResidentAssignments.Assignment assignment,
            VillageDevelopmentData.HousingUpgrade upgrade,BlockPos destination) {
        if(resident.level()!=level||!resident.isAlive()||!resident.getUUID().equals(assignment.resident())
                ||!assignment.origin().equals(BlockPos.of(upgrade.origin())))return Result.CONFLICT;
        var data=VillageDevelopmentData.get(level);
        ChunkPos settlement=new ChunkPos(assignment.settlement());
        if(!data.contains(settlement))return Result.CONFLICT;
        var renovation=data.renovation(settlement);
        if(renovation==null||!renovation.upgrade().equals(upgrade)
                ||renovation.step()<VillageRenovationPlan.changes(upgrade).size())return Result.WAITING;
        var journal=VillageResidentAssignments.get(level);
        if(!journal.forResident(resident.getUUID()).filter(assignment::equals).isPresent())return Result.CONFLICT;
        if(!VillageResidentRelocation.footprint(upgrade).intersects(new AABB(destination))
                ||destination.equals(assignment.temporaryHome()))return Result.CONFLICT;
        if(!valid(level,destination))return Result.WAITING;
        var stage=assignment.stage();
        if(stage==VillageResidentAssignments.Stage.CLEARED
                && !journal.reserveDestination(resident.getUUID(),destination))return Result.CONFLICT;
        if(!journal.destination(resident.getUUID()).filter(destination::equals).isPresent())
            return Result.CONFLICT;
        if(stage!=VillageResidentAssignments.Stage.CLEARED
                &&stage!=VillageResidentAssignments.Stage.RETURNING
                &&stage!=VillageResidentAssignments.Stage.RETURNED)return Result.CONFLICT;
        var brain=resident.getBrain();
        var home=brain.getMemory(MemoryModuleType.HOME);
        if(home.isEmpty()||!home.get().dimension().equals(level.dimension()))return Result.CONFLICT;
        var poi=level.getPoiManager();
        if(stage==VillageResidentAssignments.Stage.CLEARED) {
            BlockPos temporary=assignment.temporaryHome();
            if(home.get().pos().equals(temporary)) {
                if(!valid(level,temporary)||!VillageRenovationNavigation.safe(level,resident))return Result.WAITING;
                var site=VillageResidentRelocation.footprint(upgrade);
                if(!VillageRenovationNavigation.verifyHomeRoute(level,resident,destination,VillageRenovationNavigation.Mode.RETURN,
                        p->site.intersects(new AABB(p))))return Result.WAITING;
                if(!poi.getInRange(h->h.is(PoiTypes.HOME),temporary,1,PoiManager.Occupancy.IS_OCCUPIED)
                        .anyMatch(p->p.getPos().equals(temporary)))return Result.CONFLICT;
                if(poi.take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(destination),destination,1).isEmpty())
                    return Result.WAITING;
                if(resident.isSleeping())resident.stopSleeping();
                if(!poi.release(temporary)) {
                    poi.release(destination);
                    return Result.CONFLICT;
                }
                brain.setMemory(MemoryModuleType.HOME,GlobalPos.of(level.dimension(),destination));
                brain.eraseMemory(MemoryModuleType.WALK_TARGET);
                resident.getNavigation().stop();
            } else if(!home.get().pos().equals(destination))return Result.CONFLICT;
            if(!journal.advance(resident.getUUID(),stage,VillageResidentAssignments.Stage.RETURNING))
                return Result.CONFLICT;
            stage=VillageResidentAssignments.Stage.RETURNING;
        } else if(!home.get().pos().equals(destination))return Result.CONFLICT;
        if(!poi.getInRange(h->h.is(PoiTypes.HOME),destination,1,PoiManager.Occupancy.IS_OCCUPIED)
                .anyMatch(p->p.getPos().equals(destination)))return Result.CONFLICT;
        if(stage==VillageResidentAssignments.Stage.RETURNED || (resident.distanceToSqr(destination.getX()+.5,destination.getY()+.5,destination.getZ()+.5)<=9
                && VillageResidentRelocation.footprint(upgrade).intersects(resident.getBoundingBox()))) {
            if(stage==VillageResidentAssignments.Stage.RETURNING
                    &&!journal.advance(resident.getUUID(),stage,VillageResidentAssignments.Stage.RETURNED))
                return Result.CONFLICT;
            VillageRenovationNavigation.clear(level,resident,VillageRenovationNavigation.Mode.RETURN,destination);
            return Result.RETURNED;
        }
        if(resident.isTrading())return Result.WAITING;
        if(resident.isSleeping())resident.stopSleeping();
        var site=VillageResidentRelocation.footprint(upgrade);
        var movement=VillageRenovationNavigation.move(level,resident,destination,VillageRenovationNavigation.Mode.RETURN,
            p->site.intersects(new AABB(p)));
        return movement==VillageRenovationNavigation.Result.MOVING?Result.MOVING:Result.WAITING;
    }
}
