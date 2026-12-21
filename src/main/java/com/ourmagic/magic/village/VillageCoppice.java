package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Small managed coppice plots. Growth is a bounded village simulation, not vanilla tree generation. */
public final class VillageCoppice {
    private VillageCoppice() {}
    static void maintain(ServerLevel level, ChunkPos start, BlockPos center) {
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                || level.getRaidAt(center)!=null) return;
        var areas=VillageResourceAreas.get(level);
        var kind=VillageDevelopmentData.Work.HARVEST_WOOD;
        var targets=areas.targets(start,kind);
        // One growth operation per census, with a low chance to avoid instant regrowth.
        if (level.random.nextInt(12)==0) {
            for (BlockPos p:targets) {
                if (!level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p)
                        || !level.getBlockState(p).is(Blocks.OAK_SAPLING)
                        || !level.isEmptyBlock(p.above())
                        || !level.getBlockState(p.below()).is(net.minecraft.tags.BlockTags.DIRT)
                        || !level.getEntities(null,new net.minecraft.world.phys.AABB(p)).isEmpty()) continue;
                level.setBlockAndUpdate(p,Blocks.OAK_LOG.defaultBlockState());
                break;
            }
        }
        if (targets.size()>=8) return;
        // Establish at most one new plot per census, on clear grass only.
        for (int attempt=0;attempt<12;attempt++) {
            int dx=level.random.nextInt(33)-16,dz=level.random.nextInt(33)-16;
            if (Math.max(Math.abs(dx),Math.abs(dz))<8) continue;
            int x=center.getX()+dx,z=center.getZ()+dz;
            if (!level.hasChunk(x>>4,z>>4)) continue;
            BlockPos p=new BlockPos(x,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z);
            if (!level.getWorldBorder().isWithinBounds(p) || !level.isEmptyBlock(p)
                    || !level.isEmptyBlock(p.above()) || !level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)
                    || !level.getEntities(null,new net.minecraft.world.phys.AABB(p)).isEmpty()) continue;
            if (!areas.register(level,start,p,kind)) continue;
            if (!level.setBlockAndUpdate(p,Blocks.OAK_SAPLING.defaultBlockState())) areas.revoke(p);
            return;
        }
    }
}
