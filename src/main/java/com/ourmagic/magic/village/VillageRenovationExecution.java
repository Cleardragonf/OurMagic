package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import com.ourmagic.registry.ModVillagers;

/** Explicit single-step executor. Scheduling requires resident relocation and site reservations. */
public final class VillageRenovationExecution {
    private VillageRenovationExecution() {}
    public enum Result { PAUSED, PROGRESSED, AWAITING_INSPECTION }
    public static Result step(ServerLevel level,Villager worker,ChunkPos start) {
        if(worker.level()!=level || !worker.isAlive() || worker.isBaby() || worker.isSleeping()
                || worker.isTrading() || worker.getVillagerData().getProfession()!=ModVillagers.BUILDER.get()
                || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                || level.getRaidAt(worker.blockPosition())!=null
                || !level.getEntitiesOfClass(Monster.class,worker.getBoundingBox().inflate(12),Monster::isAlive).isEmpty()
                || !worker.getPersistentData().contains(VillageWorkerOrders.SETTLEMENT)
                || worker.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT)!=start.toLong())return Result.PAUSED;
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start))return Result.PAUSED;
        var renovation=data.renovation(start);
        if(renovation==null||!data.renovationPlanMatches(start)||!VillageRenovationPlan.loadedSite(level,renovation.upgrade()))return Result.PAUSED;
        // Recheck the entire worksite before every mutation, not only the next block.
        // Require cleared resident assignments and no occupied HOME tickets before mutation.
        BlockPos site=BlockPos.of(renovation.upgrade().origin());
        int width=Math.max(VillageConstructionTemplates.width(renovation.upgrade().existing()),
                VillageConstructionTemplates.width(renovation.upgrade().target()));
        int height=Math.max(VillageConstructionTemplates.height(renovation.upgrade().existing()),
                VillageConstructionTemplates.height(renovation.upgrade().target()));
        var bounds=new net.minecraft.world.phys.AABB(site,site.offset(width,height+1,width));
        if(!level.getEntitiesOfClass(Villager.class,bounds,v->v.isAlive() && v!=worker).isEmpty())
            return Result.PAUSED;
        var journal=VillageResidentAssignments.get(level);
        for(var a:journal.forProject(start,site)) {
            if(a.stage()!=VillageResidentAssignments.Stage.CLEARED
                    || !(level.getEntity(a.resident()) instanceof Villager resident)
                    || !resident.isAlive() || (resident!=worker&&bounds.intersects(resident.getBoundingBox())))return Result.PAUSED;
            var home=resident.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME);
            if(home.isEmpty()||!home.get().dimension().equals(level.dimension())
                    ||!home.get().pos().equals(a.temporaryHome()))return Result.PAUSED;
        }
        if(!VillageRenovationAccommodation.residents(level,renovation.upgrade()).isEmpty())return Result.PAUSED;
        if(level.getPoiManager().getInRange(h->h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),
                site,width+height,net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.IS_OCCUPIED)
                .anyMatch(p->bounds.intersects(new net.minecraft.world.phys.AABB(p.getPos()))))return Result.PAUSED;
        for(int x=0;x<width;x++)for(int z=0;z<width;z++)for(int y=0;y<=height;y++) {
            BlockPos pos=site.offset(x,y,z);
            if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)
                    ||!level.getWorldBorder().isWithinBounds(pos))
                return Result.PAUSED;
        }
        // Beds are furnished separately from structural templates. Never overwrite either half
        // through the single-block executor; a paired-bed operation must handle them first.
        var changes=VillageRenovationPlan.changes(renovation.upgrade());
        if(changes.isEmpty())return Result.PAUSED;
        if(renovation.step()>=changes.size())return Result.AWAITING_INSPECTION;
        var change=changes.get(renovation.step());
        BlockPos origin=BlockPos.of(renovation.upgrade().origin());
        BlockPos p=origin.offset(change.offset());
        if(worker.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)>36)return Result.PAUSED;
        var ownership=VillageConstructionOwnership.get(level);
        // A persisted pending operation can already be visible in a saved chunk. Only accept
        // the exact replacement with corroborating ownership; ambiguous edits stay paused.
        if(data.pendingRenovationStep(start)==renovation.step()&&VillageRenovationPlan.sameState(level.getBlockState(p),change.replacement())
                &&(change.replacement().isAir()?!ownership.owns(start,p):ownership.owns(start,p))) {
            if(!data.advanceRenovation(start,renovation.step()))return Result.PAUSED;
            return Result.PROGRESSED;
        }
        if(!VillageRenovationPlan.authorized(level,start,origin,change))return Result.PAUSED;
        if(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.BedBlock
                ||change.replacement().getBlock() instanceof net.minecraft.world.level.block.BedBlock)
            return Result.PAUSED;
        if(!data.beginRenovationStep(start,renovation.step()))return Result.PAUSED;
        if(!level.setBlockAndUpdate(p,change.replacement()))return Result.PAUSED;
        if(change.replacement().isAir())ownership.revoke(p);else ownership.record(start,p);
        if(!data.advanceRenovation(start,renovation.step()))return Result.PAUSED;
        worker.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return renovation.step()+1>=changes.size()?Result.AWAITING_INSPECTION:Result.PROGRESSED;
    }
}
