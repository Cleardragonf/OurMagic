package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Conservatively claims resource cells only in freshly generated village start chunks.
 * Later player edits revoke authorization. Existing worlds are not assumed pristine.
 */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageResourceBootstrap {
    private VillageResourceBootstrap() {}
    static void seed(ServerLevel level, ChunkPos start) {
        if (!level.hasChunk(start.x,start.z)) return;
        var areas=VillageResourceAreas.get(level);
        int wood=0, stone=0;
        for (int dx=1;dx<15;dx++) for(int dz=1;dz<15;dz++) {
            int x=start.getMinBlockX()+dx,z=start.getMinBlockZ()+dz;
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            BlockPos surface=new BlockPos(x,y-1,z);
            // Only exposed stone; never excavate under structures or soil.
            if (stone<24 && level.getBlockState(surface).is(Blocks.STONE)
                    && level.isEmptyBlock(surface.above())
                    && areas.register(level,start,surface,VillageDevelopmentData.Work.MINE_STONE)) stone++;
            // Match the existing single-log gathering executor, not arbitrary trunks.
            BlockPos log=surface;
            if (wood<16 && level.getBlockState(log).is(Blocks.OAK_LOG)
                    && level.getBlockState(log.above()).is(Blocks.OAK_LEAVES)
                    && !level.getBlockState(log.above()).getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)
                    && level.getBlockState(log.below()).is(net.minecraft.tags.BlockTags.DIRT)
                    && areas.register(level,start,log,VillageDevelopmentData.Work.HARVEST_WOOD)) wood++;
        }
    }
    @SubscribeEvent public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            VillageResourceAreas.get(level).revoke(event.getPos());
            if (event instanceof BlockEvent.EntityMultiPlaceEvent multi)
                for (var snapshot:multi.getReplacedBlockSnapshots())
                    VillageResourceAreas.get(level).revoke(snapshot.getPos());
        }
    }
    @SubscribeEvent public static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level)
            VillageResourceAreas.get(level).revoke(event.getPos());
    }
}
