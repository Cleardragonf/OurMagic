package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/** Server-thread relocation step; invoke periodically from the renovation coordinator. */
public final class VillageResidentRelocation {
    private VillageResidentRelocation() {}
    public enum Result { WAITING, MOVING, CLEARED, CONFLICT }

    public static AABB footprint(VillageDevelopmentData.HousingUpgrade upgrade) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        int width=Math.max(VillageConstructionTemplates.width(upgrade.existing()),
            VillageConstructionTemplates.width(upgrade.target()));
        int height=Math.max(VillageConstructionTemplates.height(upgrade.existing()),
            VillageConstructionTemplates.height(upgrade.target()));
        return new AABB(origin,origin.offset(width,height+1,width));
    }

    public static Result step(ServerLevel level,Villager resident,
            VillageResidentAssignments.Assignment assignment,
            VillageDevelopmentData.HousingUpgrade upgrade) {
        if(resident.level()!=level || !resident.isAlive()
                || !resident.getUUID().equals(assignment.resident())
                || !assignment.origin().equals(BlockPos.of(upgrade.origin())))return Result.CONFLICT;
        var journal=VillageResidentAssignments.get(level);
        if(!journal.forResident(resident.getUUID()).filter(assignment::equals).isPresent())
            return Result.CONFLICT;
        var stage=assignment.stage();
        if(stage!=VillageResidentAssignments.Stage.RESERVED
                && stage!=VillageResidentAssignments.Stage.RELOCATING
                && stage!=VillageResidentAssignments.Stage.CLEARED)return Result.CONFLICT;
        BlockPos target=assignment.temporaryHome();
        AABB site=footprint(upgrade);
        if(site.intersects(new AABB(target)))return Result.CONFLICT;
        if(!level.hasChunkAt(target)||!level.hasChunkAt(resident.blockPosition()))return Result.WAITING;
        var bed=level.getBlockState(target);
        if(!(bed.getBlock() instanceof net.minecraft.world.level.block.BedBlock)
                || bed.getValue(net.minecraft.world.level.block.BedBlock.PART)
                    !=net.minecraft.world.level.block.state.properties.BedPart.HEAD
                || !level.getPoiManager().exists(target,h->h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME)))
            return Result.WAITING;
        if(stage==VillageResidentAssignments.Stage.RESERVED) {
            if(!VillageRenovationRecovery.homeIs(level,resident,target)
                    &&!VillageRenovationNavigation.verifyHomeRoute(level,resident,target,VillageRenovationNavigation.Mode.RELOCATE,
                        p->!site.intersects(new AABB(p))))return Result.WAITING;
            var transfer=VillageResidentHomeTransfer.relocate(level,resident,assignment);
            if(transfer==VillageResidentHomeTransfer.Result.CONFLICT)return Result.CONFLICT;
            if(transfer==VillageResidentHomeTransfer.Result.WAITING)return Result.WAITING;
            if(!journal.advance(resident.getUUID(),stage,VillageResidentAssignments.Stage.RELOCATING))
                return Result.CONFLICT;
            stage=VillageResidentAssignments.Stage.RELOCATING;
        }
        var brain=resident.getBrain();
        var home=brain.getMemory(MemoryModuleType.HOME);
        if(home.isEmpty()||!home.get().dimension().equals(level.dimension())
                ||!home.get().pos().equals(target))return Result.CONFLICT;
        boolean outside=!site.intersects(resident.getBoundingBox());
        boolean arrived=resident.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)<=9;
        if(outside && (arrived||stage==VillageResidentAssignments.Stage.CLEARED)) {
            if(stage==VillageResidentAssignments.Stage.RELOCATING
                    && !journal.advance(resident.getUUID(),stage,VillageResidentAssignments.Stage.CLEARED))
                return Result.CONFLICT;
            VillageRenovationNavigation.clear(level,resident,VillageRenovationNavigation.Mode.RELOCATE,target);
            return Result.CLEARED;
        }
        if(resident.isTrading())return Result.WAITING;
        if(resident.isSleeping())resident.stopSleeping();
        var movement=VillageRenovationNavigation.move(level,resident,target,VillageRenovationNavigation.Mode.RELOCATE,
            p->!site.intersects(new AABB(p)));
        return movement==VillageRenovationNavigation.Result.MOVING?Result.MOVING:Result.WAITING;
    }
}
