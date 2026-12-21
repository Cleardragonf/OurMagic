package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import java.util.HashSet;

/** Active-project coordinator. Scheduling and final inspection remain separate. */
public final class VillageRenovationCoordinator {
    private VillageRenovationCoordinator() {}
    public enum Result { WAITING, RELOCATING, BUILDING, INSPECTION, COMPLETED }

    public static Result step(ServerLevel level,ChunkPos settlement,Villager builder) {
        if(builder.level()!=level||!builder.isAlive()||builder.isBaby()
                ||builder.getVillagerData().getProfession()!=com.ourmagic.registry.ModVillagers.BUILDER.get()
                ||!builder.getPersistentData().contains(VillageWorkerOrders.SETTLEMENT)
                ||builder.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT)!=settlement.toLong()
                ||!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING))
            return Result.WAITING;
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(settlement))return Result.WAITING;
        var renovation=data.renovation(settlement);
        if(renovation==null)return Result.WAITING;
        var upgrade=renovation.upgrade();
        var changes=VillageRenovationPlan.changes(upgrade);
        if(changes.isEmpty())return Result.WAITING;
        if(renovation.step()>=changes.size())return VillageRenovationCompletion.step(level,settlement,builder)?Result.COMPLETED:Result.INSPECTION;
        BlockPos origin=BlockPos.of(upgrade.origin());
        var journal=VillageResidentAssignments.get(level);
        var assignments=journal.forProject(settlement,origin);
        var site=VillageResidentRelocation.footprint(upgrade);
        int radius=Math.max(VillageConstructionTemplates.width(upgrade.existing()),VillageConstructionTemplates.width(upgrade.target()))
            +Math.max(VillageConstructionTemplates.height(upgrade.existing()),VillageConstructionTemplates.height(upgrade.target()));
        var occupied=level.getPoiManager().getInRange(h->h.is(PoiTypes.HOME),origin,radius,
            PoiManager.Occupancy.IS_OCCUPIED).map(p->p.getPos())
            .filter(p->site.intersects(new net.minecraft.world.phys.AABB(p))).toList();
        var known=new HashSet<BlockPos>();
        for(var a:assignments) {
            if(a.stage()==VillageResidentAssignments.Stage.RESERVED)known.add(a.originalHome());
        }
        // Unknown occupied HOME tickets may belong to unloaded residents. Fail closed.
        if(!known.containsAll(occupied))return Result.WAITING;
        var ids=new HashSet<java.util.UUID>();
        for(var a:assignments)ids.add(a.resident());
        for(var resident:VillageRenovationAccommodation.residents(level,upgrade))
            if(!ids.contains(resident.getUUID()))return Result.WAITING;
        boolean cleared=true;
        for(var a:assignments) {
            if(!(level.getEntity(a.resident()) instanceof Villager resident)||!resident.isAlive())
                return Result.WAITING;
            var result=VillageResidentRelocation.step(level,resident,a,upgrade);
            if(result!=VillageResidentRelocation.Result.CLEARED)cleared=false;
        }
        if(!cleared)return Result.RELOCATING;
        if(!VillageConstructionExclusion.evacuate(level,settlement,builder))return Result.RELOCATING;
        var change=changes.get(renovation.step());
        BlockPos target=origin.offset(change.offset());
        if(!level.hasChunkAt(target))return Result.WAITING;
        if(builder.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)>36) {
            builder.getNavigation().moveTo(target.getX()+.5,target.getY(),target.getZ()+.5,.6);
            return Result.WAITING;
        }
        return switch(VillageRenovationExecution.step(level,builder,settlement)) {
            case PAUSED -> Result.WAITING;
            case PROGRESSED -> Result.BUILDING;
            case AWAITING_INSPECTION -> Result.INSPECTION;
        };
    }
}
