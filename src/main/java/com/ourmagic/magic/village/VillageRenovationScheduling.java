package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import java.util.Optional;

/** Readiness assessment only; scheduling must also reserve the site and resident accommodation. */
public final class VillageRenovationScheduling {
    private VillageRenovationScheduling() {}
    public enum Status { NO_DEMAND, BUSY, NO_ELIGIBLE_HOME, UNSAFE_SITE, OCCUPIED, NEEDS_MATERIALS, READY }
    public record Assessment(Status status,VillageDevelopmentData.HousingUpgrade upgrade) {}
    public static Assessment assess(ServerLevel level,ChunkPos start) {
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start)||data.housingShortage(start)==0)return new Assessment(Status.NO_DEMAND,null);
        if(data.activeBuild(start)!=null||data.renovation(start)!=null)return new Assessment(Status.BUSY,null);
        var candidate=data.preferredHousingUpgrade(start);
        if(candidate.isEmpty())return new Assessment(Status.NO_ELIGIBLE_HOME,null);
        var upgrade=candidate.get();
        BlockPos origin=BlockPos.of(upgrade.origin());
        int width=VillageConstructionTemplates.width(upgrade.target());
        int height=VillageConstructionTemplates.height(upgrade.target());
        if(!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                ||level.getRaidAt(origin)!=null
                ||!VillageRenovationPlan.ownedPreflight(level,start,upgrade))
            return new Assessment(Status.UNSAFE_SITE,upgrade);
        AABB bounds=new AABB(origin,origin.offset(width,height+1,width));
        if(!level.getEntitiesOfClass(Villager.class,bounds,Villager::isAlive).isEmpty())
            return new Assessment(Status.OCCUPIED,upgrade);
        // Until relocation is implemented, reject any furnished residence.
        for(int x=0;x<width;x++)for(int z=0;z<width;z++)for(int y=0;y<=height;y++) {
            BlockPos p=origin.offset(x,y,z);
            if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p))return new Assessment(Status.UNSAFE_SITE,upgrade);
            if(level.getBlockState(p).getBlock() instanceof BedBlock)
                return new Assessment(Status.OCCUPIED,upgrade);
        }
        var cost=VillageRenovationMaterials.budget(upgrade).required();
        if(data.stock(start,VillageDevelopmentData.Resource.WOOD)<cost.wood()
                ||data.stock(start,VillageDevelopmentData.Resource.STONE)<cost.stone())
            return new Assessment(Status.NEEDS_MATERIALS,upgrade);
        return new Assessment(Status.READY,upgrade);
    }
}
