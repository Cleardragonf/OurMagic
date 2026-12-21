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
        if(type==VillageDevelopmentData.ProjectType.BARRACKS)return barracks();
        if(type==VillageDevelopmentData.ProjectType.GUARD_TOWER)return civic(type);
        if(type==VillageDevelopmentData.ProjectType.WARD_PLATFORM||type==VillageDevelopmentData.ProjectType.FARM)return civic(type);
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
        return type==VillageDevelopmentData.ProjectType.BARRACKS?11:VillageDevelopmentData.plannedHousingCapacity(type)>2?7:5;
    }
    public static int height(VillageDevelopmentData.ProjectType type) {
        if(type==VillageDevelopmentData.ProjectType.GUARD_TOWER)return 6;
        if(type==VillageDevelopmentData.ProjectType.BARRACKS)return 5;
        return VillageDevelopmentData.plannedHousingCapacity(type)>2?
                VillageDevelopmentData.plannedHousingCapacity(type)*2:4;
    }
    private static List<Step> barracks(){
        var result=new ArrayList<Step>();
        for(int x=0;x<11;x++)for(int z=0;z<7;z++)result.add(new Step(new BlockPos(x,0,z),Blocks.COBBLESTONE.defaultBlockState()));
        for(int y=1;y<=4;y++)for(int x=0;x<11;x++)for(int z=0;z<7;z++){
            if(x!=0&&x!=10&&z!=0&&z!=6)continue;
            if(z==0&&x>=4&&x<=6&&y<=3)continue;
            if(y==2&&(x==0||x==10)&&z==3)continue;
            result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
        }
        for(int x=0;x<11;x++)for(int z=0;z<7;z++)result.add(new Step(new BlockPos(x,5,z),Blocks.OAK_PLANKS.defaultBlockState()));
        result.add(new Step(new BlockPos(2,1,5),Blocks.GRINDSTONE.defaultBlockState()));
        return List.copyOf(result);
    }
    private static List<Step> civic(VillageDevelopmentData.ProjectType type){
        var result=new ArrayList<Step>();
        if(type==VillageDevelopmentData.ProjectType.FARM){
            for(int x=0;x<5;x++)for(int z=0;z<5;z++){
                boolean edge=x==0||x==4||z==0||z==4;
                result.add(new Step(new BlockPos(x,0,z),edge?Blocks.OAK_PLANKS.defaultBlockState():x==2&&z==2?Blocks.WATER.defaultBlockState():Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE,7)));
                if(edge&&!(x==2&&z==0))result.add(new Step(new BlockPos(x,1,z),Blocks.OAK_FENCE.defaultBlockState()));
            }
            // Water is enclosed by the dirt and board foundation before placement (move it last).
            var water=result.stream().filter(s->s.state().is(Blocks.WATER)).findFirst().orElseThrow();result.remove(water);result.add(water);
            for(int x=1;x<=3;x++)for(int z=1;z<=3;z++)if(x!=2||z!=2)
                result.add(new Step(new BlockPos(x,1,z),Blocks.WHEAT.defaultBlockState()));
        }else{
            for(int x=0;x<5;x++)for(int z=0;z<5;z++)result.add(new Step(new BlockPos(x,0,z),Blocks.COBBLESTONE.defaultBlockState()));
            if(type==VillageDevelopmentData.ProjectType.WARD_PLATFORM){
                for(int x:new int[]{0,4})for(int z:new int[]{0,4})result.add(new Step(new BlockPos(x,1,z),Blocks.COBBLESTONE_WALL.defaultBlockState()));
                result.add(new Step(new BlockPos(2,1,2),Blocks.CHISELED_STONE_BRICKS.defaultBlockState()));
            }else{
                for(int y=1;y<=4;y++)for(int x:new int[]{0,4})for(int z:new int[]{0,4})result.add(new Step(new BlockPos(x,y,z),Blocks.COBBLESTONE.defaultBlockState()));
                // Interior stair flight rises north-to-south to the open firing deck.
                for(int z=0;z<4;z++)result.add(new Step(new BlockPos(1,z+1,z),
                    Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING,net.minecraft.core.Direction.SOUTH)));
                result.add(new Step(new BlockPos(1,5,4),Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING,net.minecraft.core.Direction.SOUTH)));
                for(int x=0;x<5;x++)for(int z=0;z<5;z++){
                    if(x==1)continue; // open stair shaft, adjacent deck landing
                    result.add(new Step(new BlockPos(x,5,z),Blocks.OAK_PLANKS.defaultBlockState()));
                }
                for(int x=0;x<5;x++)for(int z=0;z<5;z++){
                    if(x==1 || (x!=0&&x!=4&&z!=0&&z!=4))continue;
                    result.add(new Step(new BlockPos(x,6,z),Blocks.OAK_FENCE.defaultBlockState()));
                }
            }
        }
        return List.copyOf(result);
    }
    private static List<Step> tallHouse(int floors) {
        var result=new ArrayList<Step>();
        for(int y=0;y<=floors*4;y++)for(int x=0;x<7;x++)for(int z=0;z<7;z++) {
            boolean edge=x==0||x==6||z==0||z==6;
            if(y==0) {
                result.add(new Step(new BlockPos(x,y,z),Blocks.COBBLESTONE.defaultBlockState()));
            } else if(y%4==0) {
                // Continuous ladder shaft with an adjacent landing on every floor.
                if(y<floors*4 && x==1 && z>=2 && z<=5)continue;
                result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
            } else if(edge) {
                if(y<=2 && x==3 && z==0)continue;
                if(y%4==2 && ((x==0||x==6)&&z==3))continue;
                result.add(new Step(new BlockPos(x,y,z),Blocks.OAK_PLANKS.defaultBlockState()));
            }
        }
        // Alternating straight stair flights along the west interior wall.
        for(int floor=0;floor<floors-1;floor++) {
            boolean north=floor%2==1;
            for(int step=0;step<4;step++) {
                int z=north?5-step:2+step;
                result.add(new Step(new BlockPos(1,floor*4+1+step,z),
                    Blocks.OAK_STAIRS.defaultBlockState().setValue(
                        net.minecraft.world.level.block.StairBlock.FACING,
                        north?net.minecraft.core.Direction.NORTH:net.minecraft.core.Direction.SOUTH)));
            }
        }
        return List.copyOf(result);
    }
}
