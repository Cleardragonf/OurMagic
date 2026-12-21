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

/** Server-thread HOME transfer. The caller owns the relocation journal and scheduling. */
public final class VillageResidentHomeTransfer {
    private VillageResidentHomeTransfer() {}

    public enum Result { TRANSFERRED, ALREADY_ASSIGNED, WAITING, CONFLICT }

    private static boolean validBed(ServerLevel level,BlockPos pos) {
        if(!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos))return false;
        var state=level.getBlockState(pos);
        return state.getBlock() instanceof BedBlock
            && state.getValue(BedBlock.PART)==BedPart.HEAD
            && level.getPoiManager().exists(pos,h->h.is(PoiTypes.HOME));
    }

    /** Only transfers an existing, expected HOME to this resident's reserved temporary bed. */
    public static Result relocate(ServerLevel level,Villager resident,
                                  VillageResidentAssignments.Assignment assignment) {
        if(resident.level()!=level || !resident.isAlive()
                || !resident.getUUID().equals(assignment.resident()))return Result.CONFLICT;
        if(assignment.stage()!=VillageResidentAssignments.Stage.RESERVED
                && assignment.stage()!=VillageResidentAssignments.Stage.RELOCATING)return Result.CONFLICT;
        BlockPos old=assignment.originalHome(), target=assignment.temporaryHome();
        if(old.equals(target))return Result.CONFLICT;
        if(!VillageAccommodationReservations.get(level)
                .reserved(new net.minecraft.world.level.ChunkPos(assignment.settlement()),assignment.origin())
                .contains(target))return Result.CONFLICT;
        if(!validBed(level,target))return Result.WAITING;
        var brain=resident.getBrain();
        var home=brain.getMemory(MemoryModuleType.HOME);
        if(home.isEmpty() || !home.get().dimension().equals(level.dimension()))return Result.CONFLICT;
        var poi=level.getPoiManager();
        if(home.get().pos().equals(target)) {
            return poi.getInRange(h->h.is(PoiTypes.HOME),target,1,PoiManager.Occupancy.IS_OCCUPIED)
                .anyMatch(p->p.getPos().equals(target))?Result.ALREADY_ASSIGNED:Result.CONFLICT;
        }
        if(!home.get().pos().equals(old))return Result.CONFLICT;
        if(!validBed(level,old))return Result.WAITING;
        if(!poi.getInRange(h->h.is(PoiTypes.HOME),old,1,PoiManager.Occupancy.IS_OCCUPIED)
                .anyMatch(p->p.getPos().equals(old)))return Result.CONFLICT;
        // Acquire the exact destination ticket before relinquishing the original HOME.
        var claimed=poi.take(h->h.is(PoiTypes.HOME),(h,p)->p.equals(target),target,1);
        if(claimed.isEmpty())return Result.WAITING;
        if(resident.isSleeping())resident.stopSleeping();
        if(!poi.release(old)) {
            poi.release(target);
            return Result.CONFLICT;
        }
        brain.setMemory(MemoryModuleType.HOME,GlobalPos.of(level.dimension(),target));
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        resident.getNavigation().stop();
        return Result.TRANSFERRED;
    }
}
