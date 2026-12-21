package com.ourmagic.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class CookingHeat {
    private CookingHeat() {}
    public interface Source {
        boolean suppliesHeat(Level level, BlockPos pos, BlockState state);
    }
    public static int units(Level level, BlockPos cookware){
        if(!isHeated(level,cookware))return 0;
        if(level.getBlockEntity(cookware.below()) instanceof com.ourmagic.block.entity.StoveEntity stove)
            return KitchenHeatControl.units(stove.heatMode(),level.getGameTime());
        return 1;
    }
    public static boolean isHeated(Level level, BlockPos cookware) {
        BlockPos below = cookware.below();
        BlockState state = level.getBlockState(below);
        if (state.getBlock() instanceof Source source) return source.suppliesHeat(level, below, state);
        return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
    }
}
