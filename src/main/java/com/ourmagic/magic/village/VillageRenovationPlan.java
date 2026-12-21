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
    private static final Map<VillageDevelopmentData.ProjectType,Map<BlockPos,BlockState>> LAYOUTS=new EnumMap<>(VillageDevelopmentData.ProjectType.class);
    private static final Map<VillageDevelopmentData.ProjectType,List<Change>> PLANS=new EnumMap<>(VillageDevelopmentData.ProjectType.class);
    private static final Map<VillageDevelopmentData.ProjectType,Integer> SIGNATURES=new EnumMap<>(VillageDevelopmentData.ProjectType.class);
    static synchronized Map<BlockPos,BlockState> layout(VillageDevelopmentData.ProjectType type) {
        return LAYOUTS.computeIfAbsent(type,VillageRenovationPlan::buildLayout);
    }
    private static Map<BlockPos,BlockState> buildLayout(VillageDevelopmentData.ProjectType type) {
        Map<BlockPos,BlockState> result=new LinkedHashMap<>();
        for(var step:VillageConstructionTemplates.steps(type)) result.put(step.offset(),step.state());
        return Collections.unmodifiableMap(result);
    }
    public static synchronized List<Change> changes(VillageDevelopmentData.HousingUpgrade upgrade) {
        if(VillageDevelopmentData.nextHousingUpgrade(upgrade.existing())!=upgrade.target())return List.of();
        return PLANS.computeIfAbsent(upgrade.existing(),VillageRenovationPlan::buildChanges);
    }
    private static List<Change> buildChanges(VillageDevelopmentData.ProjectType existing) {
        var old=layout(existing);
        var next=layout(VillageDevelopmentData.nextHousingUpgrade(existing));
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
    // Vanilla recalculates the corner shape of stairs after neighbor updates. Other properties remain exact.
    public static boolean sameState(BlockState actual,BlockState expected) {
        if(actual.equals(expected))return true;
        var shape=net.minecraft.world.level.block.StairBlock.SHAPE;
        return actual.getBlock()==expected.getBlock()&&actual.hasProperty(shape)&&expected.hasProperty(shape)
            &&actual.setValue(shape,expected.getValue(shape)).equals(expected);
    }
    /** Stable across restarts for the same ordered template, independently of block registry IDs. */
    public static synchronized int signature(VillageDevelopmentData.HousingUpgrade upgrade) {
        if(VillageDevelopmentData.nextHousingUpgrade(upgrade.existing())!=upgrade.target())return 1;
        return SIGNATURES.computeIfAbsent(upgrade.existing(),k->hashChanges(changes(upgrade)));
    }
    private static int hashChanges(List<Change> changes) {
        int hash=1;
        for(Change c:changes) {
            hash=31*hash+c.offset().hashCode();
            hash=31*hash+c.expected().toString().hashCode();
            hash=31*hash+c.replacement().toString().hashCode();
        }
        return hash;
    }
    public static boolean loadedSite(ServerLevel level,VillageDevelopmentData.HousingUpgrade upgrade) {
        BlockPos origin=BlockPos.of(upgrade.origin());
        int w=Math.max(VillageConstructionTemplates.width(upgrade.existing()),VillageConstructionTemplates.width(upgrade.target()));
        int h=Math.max(VillageConstructionTemplates.height(upgrade.existing()),VillageConstructionTemplates.height(upgrade.target()));
        BlockPos min=origin.offset(-1,0,-1),max=origin.offset(w,h,w);
        if(level.isOutsideBuildHeight(min.below())||level.isOutsideBuildHeight(max.above())
                ||!level.getWorldBorder().isWithinBounds(min)||!level.getWorldBorder().isWithinBounds(max))return false;
        for(int cx=min.getX()>>4;cx<=max.getX()>>4;cx++)for(int cz=min.getZ()>>4;cz<=max.getZ()>>4;cz++)
            if(!level.hasChunkAt(new BlockPos(cx<<4,origin.getY(),cz<<4)))return false;
        return true;
    }
    /** Recheck immediately before mutation; never infer ownership from block appearance. */
    public static boolean authorized(ServerLevel level,net.minecraft.world.level.ChunkPos start,
                                     BlockPos origin,Change change) {
        BlockPos p=origin.offset(change.offset());
        if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)
                ||level.getBlockEntity(p)!=null||!sameState(level.getBlockState(p),change.expected())
                ||!level.getEntities(null,new AABB(p)).isEmpty())return false;
        return change.expected().isAir() || VillageConstructionOwnership.get(level).owns(start,p);
    }
    public static boolean ownedPreflight(ServerLevel level,net.minecraft.world.level.ChunkPos start,
                                         VillageDevelopmentData.HousingUpgrade upgrade) {
        if(!loadedSite(level,upgrade)||!preflight(level,upgrade))return false;
        BlockPos origin=BlockPos.of(upgrade.origin());
        for(Change change:changes(upgrade)) {
            BlockPos p=origin.offset(change.offset());
            var ownership=VillageConstructionOwnership.get(level);
            if(!change.expected().isAir()&&!ownership.owns(start,p))return false;
            if(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
                var state=level.getBlockState(p);
                var facing=state.getValue(net.minecraft.world.level.block.BedBlock.FACING);
                BlockPos other=p.relative(state.getValue(net.minecraft.world.level.block.BedBlock.PART)
                    ==net.minecraft.world.level.block.state.properties.BedPart.HEAD?facing.getOpposite():facing);
                if(!level.hasChunkAt(other)||!ownership.owns(start,p)||!ownership.owns(start,other))return false;
            }
        }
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
                     )return false;
            var actual=level.getBlockState(p);
            if(level.getBlockEntity(p)!=null&&!(actual.getBlock() instanceof net.minecraft.world.level.block.BedBlock))return false;
            // Occupants are relocated after preparation; furniture is separately verified and removed.
            if(!sameState(actual,change.expected())&&!(change.expected().isAir()
                    &&actual.getBlock() instanceof net.minecraft.world.level.block.BedBlock))return false;
            if(change.offset().getY()==0 && change.expected().isAir()
                    && !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),net.minecraft.core.Direction.UP))return false;
        }
        return true;
    }
}
