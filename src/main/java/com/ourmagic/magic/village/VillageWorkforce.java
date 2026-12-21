package com.ourmagic.magic.village;

import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import java.util.List;

/** Bootstrap a single job site; vanilla villager AI claims the POI normally. */
public final class VillageWorkforce {
    private VillageWorkforce() {}
    static void assess(ServerLevel level, VillageDevelopmentData data, ChunkPos start,
                       BlockPos center, List<Villager> villagers) {
        if (villagers.isEmpty() || level.getRaidAt(center) != null
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        boolean builder = villagers.stream().anyMatch(v -> v.getVillagerData().getProfession() == ModVillagers.BUILDER.get());
        boolean lumberjack = villagers.stream().anyMatch(v -> v.getVillagerData().getProfession() == ModVillagers.LUMBERJACK.get());
        boolean miner = villagers.stream().anyMatch(v -> v.getVillagerData().getProfession() == ModVillagers.MINER.get());
        boolean eligible = villagers.stream().anyMatch(v -> !v.isBaby()
                && v.getVillagerData().getProfession() == VillagerProfession.NONE);
        if (!builder && eligible) {
            boolean station = level.getPoiManager().getInRange(
                    p -> p.value() == ModVillagers.BUILDER_POI.get(), center, 48, PoiManager.Occupancy.ANY)
                    .findAny().isPresent();
            if (!station && !data.bootstrapUsed(start)) {
                // One free starter station per settlement. No terrain replacement.
                for (int radius = 2; radius <= 12; radius++) {
                    for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        int x = center.getX()+dx, z = center.getZ()+dz;
                        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z);
                        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                                || !VillageBuildingGeneration.isVillageGround(level,pos.below())
                                || !level.getEntities(null,new AABB(pos)).isEmpty()) continue;
                        if (level.setBlockAndUpdate(pos, ModBlocks.BUILDER_WORKBENCH.get().defaultBlockState())) {
                            data.markBootstrapUsed(start);
                            return;
                        }
                    }
                }
            }
        }
        if (builder && eligible && villagers.size() >= 6 && !lumberjack
                && level.getPoiManager().getInRange(p -> p.value() == ModVillagers.LUMBERJACK_POI.get(),
                center,48,PoiManager.Occupancy.ANY).findAny().isEmpty())
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.LUMBER_WORKSHOP,1));
        if (builder && eligible && villagers.size() >= 9 && !miner
                && level.getPoiManager().getInRange(p -> p.value() == ModVillagers.MINER_POI.get(),
                center,48,PoiManager.Occupancy.ANY).findAny().isEmpty())
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.MINER_WORKSHOP,1));
    }
}
