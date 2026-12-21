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
            if (!danger && next != null) {
                if (profession == ModVillagers.BUILDER.get())
                    work = data.chooseNextWork(start, false, lumberjack, miner);
                else if (profession == ModVillagers.LUMBERJACK.get()
                        && data.stock(start, VillageDevelopmentData.Resource.WOOD) < next.wood)
                    work = VillageDevelopmentData.Work.HARVEST_WOOD;
                else if (profession == ModVillagers.MINER.get()
                        && data.stock(start, VillageDevelopmentData.Resource.STONE) < next.stone)
                    work = VillageDevelopmentData.Work.MINE_STONE;
            }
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
