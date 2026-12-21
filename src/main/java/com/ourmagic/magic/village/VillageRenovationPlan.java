package com.ourmagic.magic.village;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.*;

/** Read-only renovation planner. Does not authorize or perform block removal. */
public final class VillageRenovationPlan {
    private VillageRenovationPlan() {}
    public record Change(BlockPos offset, BlockState expected, BlockState replacement) {}
    private static Map<BlockPos,BlockState> layout(VillageDevelopmentData.ProjectType type) {
        Map<BlockPos,BlockState> result=new LinkedHashMap<>();
        for(var step:VillageConstructionTemplates.steps(type)) result.put(step.offset(),step.state());
        return result;
    }
    public static List<Change> changes(VillageDevelopmentData.HousingUpgrade upgrade) {
        if(VillageDevelopmentData.nextHousingUpgrade(upgrade.existing())!=upgrade.target())return List.of();
        var old=layout(upgrade.existing());
        var next=layout(upgrade.target());
        BlockState air=Blocks.AIR.defaultBlockState();
        List<Change> removal=new ArrayList<>(), placement=new ArrayList<>();
        old.forEach((pos,state)->{
            if(!next.containsKey(pos))removal.add(new Change(pos,state,air));
        });
        removal.sort(Comparator.comparingInt((Change c)->c.offset().getY()).reversed());
        next.forEach((pos,state)->{
            BlockState previous=old.getOrDefault(pos,air);
            if(!previous.equals(state))placement.add(new Change(pos,previous,state));
        });
        removal.addAll(placement);
        return List.copyOf(removal);
    }
    /** Recheck immediately before mutation; never infer ownership from block appearance. */
    public static boolean authorized(ServerLevel level,net.minecraft.world.level.ChunkPos start,
                                     BlockPos origin,Change change) {
        BlockPos p=origin.offset(change.offset());
        if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)
                ||level.getBlockEntity(p)!=null||!level.getBlockState(p).equals(change.expected())
                ||!level.getEntities(null,new AABB(p)).isEmpty())return false;
        return change.expected().isAir() || VillageConstructionOwnership.get(level).owns(start,p);
    }
    public static boolean ownedPreflight(ServerLevel level,net.minecraft.world.level.ChunkPos start,
                                         VillageDevelopmentData.HousingUpgrade upgrade) {
        if(!preflight(level,upgrade))return false;
        BlockPos origin=BlockPos.of(upgrade.origin());
        for(Change change:changes(upgrade))if(!authorized(level,start,origin,change))return false;
        return true;
    }
    /** Conservative initial checks; provenance and temporary housing checks are still required. */
    public static boolean preflight(ServerLevel level,VillageDevelopmentData.HousingUpgrade upgrade) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        var changes=changes(upgrade);
        if(changes.isEmpty())return false;
        for(Change change:changes) {
            BlockPos p=origin.offset(change.offset());
            if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)
                    ||level.getBlockEntity(p)!=null||!level.getBlockState(p).equals(change.expected())
                    ||!level.getEntities(null,new AABB(p)).isEmpty())return false;
            if(change.offset().getY()==0 && change.expected().isAir()
                    && !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),net.minecraft.core.Direction.UP))return false;
        }
        return true;
    }
}
