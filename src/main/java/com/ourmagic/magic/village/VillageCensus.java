package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Bounded loaded-area census. Never substitutes an unloaded population with zero. */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageCensus {
    private static final int RADIUS = 48;
    private static final java.util.Map<ServerLevel, Integer> CURSORS = new java.util.WeakHashMap<>();
    private VillageCensus() {}
    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.getGameTime() % 200 != 0) return;
        VillageDevelopmentData data = VillageDevelopmentData.get(level);
        var keys = data.settlementKeys();
        if (keys.isEmpty()) return;
        int cursor = Math.floorMod(CURSORS.getOrDefault(level, 0), keys.size());
        int count = Math.min(2, keys.size());
        for (int i = 0; i < count; i++) {
            ChunkPos start = new ChunkPos(keys.get((cursor + i) % keys.size()));
            observe(level, data, start);
        }
        CURSORS.put(level, (cursor + count) % keys.size());
    }
    private static void observe(ServerLevel level, VillageDevelopmentData data, ChunkPos start) {
        int x = start.getMinBlockX() + 8, z = start.getMinBlockZ() + 8;
        for (int cx = (x-RADIUS)>>4; cx <= (x+RADIUS)>>4; cx++)
            for (int cz = (z-RADIUS)>>4; cz <= (z+RADIUS)>>4; cz++)
                if (!level.hasChunk(cx, cz)) return;
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos center = new BlockPos(x, y, z);
        AABB bounds = new AABB(center).inflate(RADIUS, 24, RADIUS);
        var villagers = level.getEntitiesOfClass(Villager.class, bounds, Villager::isAlive);
        int population = villagers.size();
        int beds = (int)level.getPoiManager().getInRange(
                holder -> holder.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),
                center, RADIUS, PoiManager.Occupancy.ANY)
                .filter(poi -> bounds.contains(net.minecraft.world.phys.Vec3.atCenterOf(poi.getPos())))
                .count();
        data.observe(start, population, beds, level.getGameTime());
        int threats = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                new AABB(center).inflate(24,12,24), net.minecraft.world.entity.LivingEntity::isAlive).size();
        VillageCorruptionData.observe(level,start,center,population,threats);
        VillageWorkforce.assess(level, data, start, center, villagers);
        if (villagers.stream().anyMatch(v -> !v.isBaby() && (v.getVillagerData().getProfession() == com.ourmagic.registry.ModVillagers.BUILDER.get() || v.getVillagerData().getProfession() == com.ourmagic.registry.ModVillagers.LUMBERJACK.get())))
            VillageCoppice.maintain(level, start, center);
        for(var entry:data.completedBuildings(start).entrySet())if(entry.getValue()==VillageDevelopmentData.ProjectType.BARRACKS){
            BlockPos origin=BlockPos.of(entry.getKey()).above();
            if(level.hasChunkAt(origin.offset(2,0,5))&&level.getBlockState(origin.offset(2,0,5)).is(net.minecraft.world.level.block.Blocks.GRINDSTONE))
                VillageGuardRoster.registerManaged(level,start,origin);
        }
        if(population>=9&&VillageGuardRoster.count(level,start)<data.desiredBarracks(start))
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.BARRACKS,1));
        var buildings=data.completedBuildings(start);
        if(population>=12&&buildings.values().stream().noneMatch(t->t==VillageDevelopmentData.ProjectType.FARM))
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.FARM,1));
        if(population>=21&&buildings.values().stream().noneMatch(t->t==VillageDevelopmentData.ProjectType.WARD_PLATFORM))
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.WARD_PLATFORM,1));
        if(population>=41&&buildings.values().stream().noneMatch(t->t==VillageDevelopmentData.ProjectType.GUARD_TOWER))
            data.enqueue(start,new VillageDevelopmentData.Project(VillageDevelopmentData.ProjectType.GUARD_TOWER,1));
        VillageInfrastructureData.get(level).nextTurn(start);
        VillageInfrastructurePlanner.plan(level,data,start,center);
        VillageWorkerOrders.assign(level, data, start, center, villagers);
    }
}
