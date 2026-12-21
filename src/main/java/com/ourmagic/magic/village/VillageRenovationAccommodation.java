package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import java.util.List;
import java.util.Comparator;

/** Read-only accommodation survey. Does not release or claim villager HOME memories. */
public final class VillageRenovationAccommodation {
    private VillageRenovationAccommodation() {}
    public record Survey(List<BlockPos> affectedHomes,List<BlockPos> spareHomes) {
        public int shortage() { return Math.max(0,affectedHomes.size()-spareHomes.size()); }
    }
    private static boolean inside(BlockPos p,BlockPos origin,int width,int height) {
        return p.getX()>=origin.getX() && p.getX()<origin.getX()+width
            && p.getZ()>=origin.getZ() && p.getZ()<origin.getZ()+width
            && p.getY()>=origin.getY() && p.getY()<=origin.getY()+height;
    }
    public static Survey survey(ServerLevel level,ChunkPos start,VillageDevelopmentData.HousingUpgrade upgrade) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        int width=VillageConstructionTemplates.width(upgrade.target());
        int height=VillageConstructionTemplates.height(upgrade.target());
        var manager=level.getPoiManager();
        var affected=manager.getInRange(h->h.is(PoiTypes.HOME),origin,height+width,
                PoiManager.Occupancy.ANY)
            .map(p->p.getPos()).filter(p->inside(p,origin,width,height))
            .filter(level::hasChunkAt).distinct().toList();
        var spare=manager.getInRange(h->h.is(PoiTypes.HOME),origin,48,
                PoiManager.Occupancy.HAS_SPACE)
            .map(p->p.getPos()).filter(p->!inside(p,origin,width,height))
            .filter(level::hasChunkAt)
            .filter(p->Math.abs((long)p.getX()-start.getMinBlockX()-8)<=48
                    && Math.abs((long)p.getZ()-start.getMinBlockZ()-8)<=48)
            .filter(p->level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.BedBlock)
            .sorted(Comparator.comparingDouble(p->p.distSqr(origin)))
            .distinct().toList();
        return new Survey(List.copyOf(affected),List.copyOf(spare));
    }
}
