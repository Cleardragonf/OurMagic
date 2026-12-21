package com.ourmagic.magic.village;

import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import java.util.List;

/** Assigns temporary work orders without modifying vanilla profession, inventory or brain. */
public final class VillageWorkerOrders {
    public static final String ORDER = "OurMagicVillageWork";
    public static final String SETTLEMENT = "OurMagicVillageStart";
    public static final String ASSIGNED_AT = "OurMagicVillageAssignedAt";
    private VillageWorkerOrders() {}

    static void assign(ServerLevel level, VillageDevelopmentData data, ChunkPos start,
                       BlockPos center, List<Villager> villagers) {
        boolean danger = level.getRaidAt(center) != null
                || !level.getEntitiesOfClass(Monster.class, new AABB(center).inflate(24, 12, 24),
                        Monster::isAlive).isEmpty()
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        boolean lumberjack = villagers.stream().anyMatch(v -> !v.isBaby() &&
                v.getVillagerData().getProfession() == ModVillagers.LUMBERJACK.get());
        boolean miner = villagers.stream().anyMatch(v -> !v.isBaby() &&
                v.getVillagerData().getProfession() == ModVillagers.MINER.get());
        var projects = data.projects(start);
        var next = projects.isEmpty() ? null : projects.get(0).type();
        var active=data.renovation(start);
        var costs=active==null?null:VillageRenovationMaterials.remaining(active.upgrade(),active.step()+(data.pendingRenovationStep(start)==active.step()?1:0)).required();
        int woodNeeded=next==null?0:next.wood, stoneNeeded=next==null?0:next.stone;
        if(active!=null) {
            woodNeeded=costs.wood(); stoneNeeded=costs.stone();
            var report=VillageRenovationInspection.inspect(level,start);
            int furnish=active.step()<VillageRenovationPlan.changes(active.upgrade()).size()
                ?VillageDevelopmentData.plannedHousingCapacity(active.upgrade().target())
                :Math.max(0,report.required()-report.homes().size());
            woodNeeded=Math.max(woodNeeded,furnish*VillageDevelopmentData.BED_WOOD_COST);
        } else if(data.activeBuild(start)==null && data.housingShortage(start)>0) {
            var candidate=data.preferredHousingUpgrade(start);
            if(candidate.isPresent()) {
                var supply=VillageRenovationMaterials.budget(candidate.get()).required();
                woodNeeded=Math.max(woodNeeded,supply.wood());
                stoneNeeded=Math.max(stoneNeeded,supply.stone());
            }
        }
        if(data.emergencyBedNeeded(start)) {
            if(active!=null||data.housingShortage(start)>0)woodNeeded=Math.max(woodNeeded,VillageDevelopmentData.BED_WOOD_COST);
            else data.setEmergencyBedNeeded(start,false);
        }
        var infra=VillageInfrastructureData.get(level);
        var task=infra.next(start);
        boolean infrastructure=task!=null&&active==null&&data.activeBuild(start)==null
            &&VillagePhaseVPolicy.infrastructureTurn(infra.turn(start),data.housingShortage(start)>0,next!=null);
        if(infrastructure){woodNeeded=task.kind().wood;stoneNeeded=task.kind().stone;}
        else if(active==null&&data.activeBuild(start)==null&&next==null&&VillageGuardRoster.recruitmentDemand(level,start)){woodNeeded=Math.max(woodNeeded,4);stoneNeeded=Math.max(stoneNeeded,8);}
        for (Villager villager : villagers) {
            var profession = villager.getVillagerData().getProfession();
            var tag = villager.getPersistentData();
            boolean worker = !villager.isBaby() && (profession == ModVillagers.BUILDER.get()
                    || profession == ModVillagers.LUMBERJACK.get() || profession == ModVillagers.MINER.get());
            if (!worker) {
                tag.remove(ORDER); tag.remove(SETTLEMENT); tag.remove(ASSIGNED_AT);
                continue;
            }
            // In overlapping census areas, use the nearest registered settlement.
            long nearest = start.toLong();
            double distance = Double.MAX_VALUE;
            for (long key : data.settlementKeys()) {
                ChunkPos candidate = new ChunkPos(key);
                double dx = villager.getX() - (candidate.getMinBlockX()+8);
                double dz = villager.getZ() - (candidate.getMinBlockZ()+8);
                double d = dx*dx+dz*dz;
                if (d < distance || (d == distance && key < nearest)) {
                    distance = d; nearest = key;
                }
            }
            if (nearest != start.toLong()) continue;
            var work = VillageDevelopmentData.Work.IDLE;
            if (!danger && (infrastructure || next != null || active != null || data.activeBuild(start)!=null || woodNeeded>0 || stoneNeeded>0)) {
                if (profession == ModVillagers.BUILDER.get())
                    work = infrastructure?data.chooseWork(start,false,true,woodNeeded,stoneNeeded,lumberjack,miner):active!=null
                        ?(data.pendingRenovationStep(start)==active.step()?VillageDevelopmentData.Work.BUILD
                            :data.chooseWork(start,false,true,woodNeeded,stoneNeeded,lumberjack,miner))
                        :data.activeBuild(start)!=null?VillageDevelopmentData.Work.BUILD
                        :data.chooseWork(start,false,next!=null||(data.housingShortage(start)>0
                            &&data.preferredHousingUpgrade(start).isPresent()),woodNeeded,stoneNeeded,lumberjack,miner);
                else if (profession == ModVillagers.LUMBERJACK.get()
                        && data.stock(start, VillageDevelopmentData.Resource.WOOD) < woodNeeded)
                    work = VillageDevelopmentData.Work.HARVEST_WOOD;
                else if (profession == ModVillagers.MINER.get()
                        && data.stock(start, VillageDevelopmentData.Resource.STONE) < stoneNeeded)
                    work = VillageDevelopmentData.Work.MINE_STONE;
            }
            if(infrastructure&&work==VillageDevelopmentData.Work.BUILD)work=VillageDevelopmentData.Work.INFRASTRUCTURE;
            tag.putString(ORDER, work.name());
            tag.putLong(SETTLEMENT, start.toLong());
            tag.putLong(ASSIGNED_AT, level.getGameTime());
            VillageResourceAreas.assign(level, villager, start);
        }
    }

    /** Expired orders are never executable; callers must also recheck site safety. */
    public static VillageDevelopmentData.Work current(Villager villager, long now) {
        var tag = villager.getPersistentData();
        if (!tag.contains(ASSIGNED_AT) || now < tag.getLong(ASSIGNED_AT)
                || now - tag.getLong(ASSIGNED_AT) > 1200) return VillageDevelopmentData.Work.IDLE;
        try { return VillageDevelopmentData.Work.valueOf(tag.getString(ORDER)); }
        catch (IllegalArgumentException ignored) { return VillageDevelopmentData.Work.IDLE; }
    }
}
