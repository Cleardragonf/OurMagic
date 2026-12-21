package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;

/** Furnish spare, sheltered space in a different registered residence. Never clear terrain or evict an occupant. */
public final class VillageEmergencyAccommodation {
    private VillageEmergencyAccommodation() {}
    private record Slot(BlockPos foot,Direction facing,BlockPos approach) {}
    private static boolean loaded(ServerLevel l,BlockPos p) {
        return l.hasChunkAt(p)&&!l.isOutsideBuildHeight(p)&&l.getWorldBorder().isWithinBounds(p);
    }
    private static boolean standing(ServerLevel l,BlockPos p) {
        return loaded(l,p)&&loaded(l,p.above())&&loaded(l,p.below())
            &&l.isEmptyBlock(p)&&l.isEmptyBlock(p.above())
            &&l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP);
    }
    private static boolean safe(ServerLevel l,ChunkPos start,BlockPos p,AABB excluded) {
        var ownership=VillageConstructionOwnership.get(l);
        return standing(l,p)&&loaded(l,p.above(3))&&!excluded.intersects(new AABB(p))
            &&!VillageRenovationRecovery.inActiveSite(VillageDevelopmentData.get(l),p)
            &&ownership.owns(start,p.below())&&ownership.owns(start,p.above(3))
            &&l.getBlockState(p.above(3)).isFaceSturdy(l,p.above(3),Direction.DOWN)
            &&l.getEntities(null,new AABB(p).expandTowards(0,1,0)).isEmpty()
            &&!l.getPoiManager().exists(p,h->h.is(PoiTypes.HOME));
    }
    private static double distance(Villager builder,BlockPos p) {
        return builder.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5);
    }
    public static boolean buildOne(ServerLevel level,ChunkPos start,VillageDevelopmentData.HousingUpgrade upgrade,Villager builder) {
        var data=VillageDevelopmentData.get(level);
        int cost=VillageDevelopmentData.BED_WOOD_COST;
        if(data.contains(start))data.setEmergencyBedNeeded(start,true);
        if(builder==null||!builder.isAlive()||builder.isTrading()||builder.isSleeping()
                ||!data.contains(start)||data.stock(start,VillageDevelopmentData.Resource.WOOD)<cost
                ||!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))return false;
        var excluded=VillageResidentRelocation.footprint(upgrade).inflate(1);
        var buildings=new LinkedHashMap<Long,VillageDevelopmentData.ProjectType>(data.residences(start));
        for(long raw:data.cottages(start))buildings.put(raw,VillageDevelopmentData.ProjectType.COTTAGE);
        var slots=new ArrayList<Slot>();
        for(var entry:buildings.entrySet()) {
            if(entry.getKey()==upgrade.origin())continue;
            BlockPos origin=BlockPos.of(entry.getKey());int width=VillageConstructionTemplates.width(entry.getValue());
            // Ground-floor only: do not assume an upper story is reachable.
            for(int x=1;x<width-1;x++)for(int z=1;z<width-1;z++) {
                if(x==width/2)continue; // preserve main doorway aisle
                BlockPos foot=origin.offset(x,1,z);
                for(Direction d:List.of(Direction.NORTH,Direction.SOUTH)) {
                    BlockPos head=foot.relative(d),approach=foot.relative(d.getClockWise());
                    if(head.getZ()<=origin.getZ()||head.getZ()>=origin.getZ()+width-1)continue;
                    if(!standing(level,approach))approach=foot.relative(d.getCounterClockWise());
                    if(!standing(level,approach)||!safe(level,start,foot,excluded)||!safe(level,start,head,excluded)
                            ||level.getRaidAt(foot)!=null||!level.getEntitiesOfClass(Monster.class,new AABB(foot).inflate(12),Monster::isAlive).isEmpty())continue;
                    if(distance(builder,foot)>48*48)continue;
                    slots.add(new Slot(foot,d,approach));
                }
            }
        }
        slots.sort(Comparator.comparingDouble(s->distance(builder,s.approach())));
        if(slots.isEmpty())return false;
        Slot slot=slots.get(0);BlockPos foot=slot.foot(),head=foot.relative(slot.facing());
        if(distance(builder,foot)>16) {
            VillageRenovationNavigation.move(level,builder,slot.approach(),VillageRenovationNavigation.Mode.WORK,p->!VillageRenovationRecovery.inActiveSite(data,p));
            return false;
        }
        for(var entity:level.getAllEntities())if(entity instanceof Villager v&&v.isAlive()
                &&v.getBrain().getMemory(MemoryModuleType.HOME)
                    .filter(h->h.dimension().equals(level.dimension())&&(h.pos().equals(foot)||h.pos().equals(head))).isPresent())return false;
        if(!safe(level,start,foot,excluded)||!safe(level,start,head,excluded)||!data.consume(start,cost,0))return false;
        var bed=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,slot.facing()).setValue(BedBlock.PART,BedPart.FOOT);
        if(!level.setBlock(foot,bed,18)) {data.deposit(start,VillageDevelopmentData.Resource.WOOD,cost);return false;}
        if(!level.setBlock(head,bed.setValue(BedBlock.PART,BedPart.HEAD),18)) {
            if(level.setBlock(foot,Blocks.AIR.defaultBlockState(),18))data.deposit(start,VillageDevelopmentData.Resource.WOOD,cost);
            return false;
        }
        var ownership=VillageConstructionOwnership.get(level);ownership.record(start,foot);ownership.record(start,head);
        level.updateNeighborsAt(foot,Blocks.RED_BED);level.updateNeighborsAt(head,Blocks.RED_BED);
        builder.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        data.setEmergencyBedNeeded(start,false);
        // Permanent safe village capacity, not a disposable bed. The next recovery tick checks vanilla HOME registration.
        return true;
    }
}
