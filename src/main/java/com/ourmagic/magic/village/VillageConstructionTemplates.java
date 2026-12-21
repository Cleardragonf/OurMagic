package com.ourmagic.magic.village;

import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/** Ordered, deterministic prototype construction plans. Coordinates relative to floor origin. */
public final class VillageConstructionTemplates {
    private VillageConstructionTemplates() {}
    public record Step(BlockPos offset, BlockState state) {}
    public static List<Step> steps(VillageDevelopmentData.ProjectType type) {
        if (type != VillageDevelopmentData.ProjectType.COTTAGE
                && type != VillageDevelopmentData.ProjectType.LUMBER_WORKSHOP
                && type != VillageDevelopmentData.ProjectType.MINER_WORKSHOP) return List.of();
        var result = new ArrayList<Step>();
        // 5x5 foundation, three-block walls, open doorway, flat roof.
        for(int x=0;x<5;x++) for(int z=0;z<5;z++)
            result.add(new Step(new BlockPos(x,0,z),Blocks.COBBLESTONE.defaultBlockState()));
        for(int y=1;y<=3;y++) for(int x=0;x<5;x++) for(int z=0;z<5;z++) {
            if(x!=0 && x!=4 && z!=0 && z!=4) continue;
            if(z==0 && x==2 && y<=2) continue;
            if(y==2 && ((x==0 || x==4) && z==2)) continue;
            result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
        }
        for(int x=0;x<5;x++) for(int z=0;z<5;z++)
            result.add(new Step(new BlockPos(x,4,z),Blocks.OAK_PLANKS.defaultBlockState()));
        if(type==VillageDevelopmentData.ProjectType.LUMBER_WORKSHOP)
            result.add(new Step(new BlockPos(1,1,3),ModBlocks.LUMBERJACK_WORKBENCH.get().defaultBlockState()));
        if(type==VillageDevelopmentData.ProjectType.MINER_WORKSHOP)
            result.add(new Step(new BlockPos(1,1,3),ModBlocks.MINER_WORKBENCH.get().defaultBlockState()));
        return List.copyOf(result);
    }
}
