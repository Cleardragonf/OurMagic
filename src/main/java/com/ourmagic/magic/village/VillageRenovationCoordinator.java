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
        if(renovation==null||!VillageRenovationRecovery.reconcile(level,settlement,builder))return Result.WAITING;
        renovation=data.renovation(settlement);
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
            if(resident==builder&&a.stage()==VillageResidentAssignments.Stage.CLEARED
                    &&VillageRenovationRecovery.homeIs(level,resident,a.temporaryHome()))continue;
            var result=VillageResidentRelocation.step(level,resident,a,upgrade);
            if(result!=VillageResidentRelocation.Result.CLEARED)cleared=false;
        }
        if(!cleared)return Result.RELOCATING;
        if(!VillageConstructionExclusion.evacuate(level,settlement,builder))return Result.RELOCATING;
        // Remove only paired, mod-owned old beds after the property is confirmed vacant.
        // Do this before any structural support can be removed by neighbor updates.
        var ownership=VillageConstructionOwnership.get(level);
        int width=Math.max(VillageConstructionTemplates.width(upgrade.existing()),VillageConstructionTemplates.width(upgrade.target()));
        int height=Math.max(VillageConstructionTemplates.height(upgrade.existing()),VillageConstructionTemplates.height(upgrade.target()));
        for(int x=0;x<width;x++)for(int z=0;z<width;z++)for(int y=1;y<=height;y++) {
            BlockPos head=origin.offset(x,y,z);var state=level.getBlockState(head);
            if(!(state.getBlock() instanceof net.minecraft.world.level.block.BedBlock)
                    ||state.getValue(net.minecraft.world.level.block.BedBlock.PART)!=net.minecraft.world.level.block.state.properties.BedPart.HEAD)continue;
            var direction=state.getValue(net.minecraft.world.level.block.BedBlock.FACING);
            BlockPos foot=head.relative(direction.getOpposite());
            if(!ownership.owns(settlement,head)||!ownership.owns(settlement,foot)) {
                // Never destroy someone else's bed or undermine its support.
                BlockPos next=origin.offset(changes.get(renovation.step()).offset());
                if(next.equals(head)||next.equals(foot)||next.equals(head.below())||next.equals(foot.below()))return Result.WAITING;
                continue;
            }
            if(!withinReach(builder,foot)){approach(level,builder,foot);return Result.WAITING;}
            return VillageRenovationBeds.remove(level,settlement,foot,direction,builder)==VillageRenovationBeds.Result.REMOVED
                ?Result.BUILDING:Result.WAITING;
        }
        var change=changes.get(renovation.step());
        BlockPos target=origin.offset(change.offset());
        if(!level.hasChunkAt(target))return Result.WAITING;
        if(!withinReach(builder,target)) {
            approach(level,builder,target);
            return Result.WAITING;
        }
        return switch(VillageRenovationExecution.step(level,builder,settlement)) {
            case PAUSED -> Result.WAITING;
            case PROGRESSED -> Result.BUILDING;
            case AWAITING_INSPECTION -> Result.INSPECTION;
        };
    }
    static boolean withinReach(Villager builder,BlockPos target) {
        return builder.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)<=36;
    }

    /** Choose a reachable standing position, not the solid target block or an unreachable roof. */
    static boolean approach(ServerLevel level,Villager builder,BlockPos target) {
        var candidates=new java.util.ArrayList<BlockPos>();
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=-3;dy<=2;dy++) {
            BlockPos p=target.offset(dx,dy,dz);
            if(p.distSqr(target)>25||!level.hasChunkAt(p)||level.isOutsideBuildHeight(p.below())
                    ||level.isOutsideBuildHeight(p.above())||!level.getWorldBorder().isWithinBounds(p))continue;
            if(!level.getBlockState(p).getCollisionShape(level,p).isEmpty()
                    ||!level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty()
                    ||!level.getBlockState(p.below()).isFaceSturdy(level,p.below(),net.minecraft.core.Direction.UP))continue;
            candidates.add(p);
        }
        candidates.sort(java.util.Comparator.comparingDouble(p->builder.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)));
        for(BlockPos p:candidates.stream().limit(12).toList()) {
            var path=builder.getNavigation().createPath(p,0);
            if(path!=null&&path.canReach())return builder.getNavigation().moveTo(path,.6);
        }
        return false;
    }
}
