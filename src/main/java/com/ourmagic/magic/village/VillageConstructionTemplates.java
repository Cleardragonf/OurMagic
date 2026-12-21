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
        int floors=switch(type) {
            case TOWNHOUSE -> 2;
            case LARGE_TOWNHOUSE -> 3;
            case RESIDENTIAL_HALL -> 4;
            default -> 0;
        };
        if(floors>0)return tallHouse(floors);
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
    public static int width(VillageDevelopmentData.ProjectType type) {
        return VillageDevelopmentData.plannedHousingCapacity(type)>2?7:5;
    }
    public static int height(VillageDevelopmentData.ProjectType type) {
        return VillageDevelopmentData.plannedHousingCapacity(type)>2?
                VillageDevelopmentData.plannedHousingCapacity(type)*2:4;
    }
    private static List<Step> tallHouse(int floors) {
        var result=new ArrayList<Step>();
        for(int y=0;y<=floors*4;y++)for(int x=0;x<7;x++)for(int z=0;z<7;z++) {
            boolean edge=x==0||x==6||z==0||z==6;
            if(y==0) {
                result.add(new Step(new BlockPos(x,y,z),Blocks.COBBLESTONE.defaultBlockState()));
            } else if(y%4==0) {
                // Continuous ladder shaft with an adjacent landing on every floor.
                if(y<floors*4 && x==1 && z==1)continue;
                result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
            } else if(edge) {
                if(y<=2 && x==3 && z==0)continue;
                if(y%4==2 && ((x==0||x==6)&&z==3))continue;
                result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
            }
        }
        // Ladders are a prototype access method; villager stair navigation is not assumed.
        for(int y=1;y<floors*4;y++)
            result.add(new Step(new BlockPos(1,y,1),Blocks.LADDER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LadderBlock.FACING,net.minecraft.core.Direction.EAST)));
        return List.copyOf(result);
    }
}
