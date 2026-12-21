package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.entity.npc.Villager;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Explicitly authorized resource cells, dimension-local and persistent.
 * Only a managed-site creator may register cells; proximity alone is not authorization.
 */
public final class VillageResourceAreas extends SavedData {
    private record Cell(long settlement, VillageDevelopmentData.Work kind) {}
    private final Map<BlockPos, Cell> cells = new LinkedHashMap<>();
    public static VillageResourceAreas get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageResourceAreas::load,
                VillageResourceAreas::new, "ourmagic_village_resource_areas");
    }
    public boolean register(ServerLevel level, ChunkPos settlement, BlockPos pos,
                            VillageDevelopmentData.Work kind) {
        if (!VillageDevelopmentData.get(level).contains(settlement)
                || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || level.isOutsideBuildHeight(pos)
                || Math.abs((long)pos.getX()-settlement.getMinBlockX()-8)>48
                || Math.abs((long)pos.getZ()-settlement.getMinBlockZ()-8)>48
                || !gathering(kind) || cells.containsKey(pos)
                || cells.values().stream().filter(c -> c.settlement()==settlement.toLong()).count()>=128)
            return false;
        cells.put(pos.immutable(),new Cell(settlement.toLong(),kind));
        setDirty();
        return true;
    }
    public boolean permits(ChunkPos settlement, BlockPos pos, VillageDevelopmentData.Work kind) {
        Cell c=cells.get(pos);
        return c!=null && c.settlement()==settlement.toLong() && c.kind()==kind;
    }
    public void revoke(BlockPos pos) {
        if (cells.remove(pos)!=null) setDirty();
    }
    public List<BlockPos> targets(ChunkPos settlement, VillageDevelopmentData.Work kind) {
        return cells.entrySet().stream().filter(e -> e.getValue().settlement()==settlement.toLong()
                && e.getValue().kind()==kind).map(Map.Entry::getKey).toList();
    }
    static void assign(ServerLevel level, Villager worker, ChunkPos settlement) {
        var kind=VillageWorkerOrders.current(worker,level.getGameTime());
        if (!gathering(kind)) return;
        var areas=get(level);
        var targets=areas.targets(settlement,kind).stream()
                .filter(level::hasChunkAt)
                .sorted(java.util.Comparator.comparingDouble(p -> worker.distanceToSqr(p.getX()+0.5,p.getY()+0.5,p.getZ()+0.5)))
                .limit(16).toList();
        for (BlockPos pos:targets)
            if (VillageGathering.designate(level,worker,pos,kind)) return;
    }
    private static boolean gathering(VillageDevelopmentData.Work kind) {
        return kind==VillageDevelopmentData.Work.HARVEST_WOOD || kind==VillageDevelopmentData.Work.MINE_STONE;
    }
    private static VillageResourceAreas load(CompoundTag tag) {
        var data=new VillageResourceAreas();
        for (Tag raw:tag.getList("Cells",Tag.TAG_COMPOUND)) {
            var entry=(CompoundTag)raw;
            try {
                var kind=VillageDevelopmentData.Work.valueOf(entry.getString("Kind"));
                if (gathering(kind)) data.cells.putIfAbsent(BlockPos.of(entry.getLong("Pos")),
                        new Cell(entry.getLong("Settlement"),kind));
            } catch (IllegalArgumentException ignored) {}
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var list=new ListTag();
        cells.forEach((pos,cell)->{
            var entry=new CompoundTag();
            entry.putLong("Pos",pos.asLong());
            entry.putLong("Settlement",cell.settlement());
            entry.putString("Kind",cell.kind().name());
            list.add(entry);
        });
        tag.put("Cells",list);
        return tag;
    }
}
