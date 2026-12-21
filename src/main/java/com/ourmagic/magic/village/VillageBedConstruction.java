package com.ourmagic.magic.village;

import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Initial physical construction executor: two-block vanilla beds on clear ground. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageBedConstruction {
    private VillageBedConstruction() {}
    private static final String SITE="OurMagicBedSite";
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel level)
                || v.tickCount%40!=0 || !v.isAlive() || v.isBaby()) return;
        var tag=v.getPersistentData();
        if (v.getVillagerData().getProfession()!=ModVillagers.BUILDER.get()
                || VillageWorkerOrders.current(v,level.getGameTime())!=VillageDevelopmentData.Work.BUILD
                || !tag.contains(VillageWorkerOrders.SETTLEMENT)
                || v.isSleeping() || v.isTrading()
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                || level.getRaidAt(v.blockPosition())!=null
                || !level.getEntitiesOfClass(Monster.class,v.getBoundingBox().inflate(12),Monster::isAlive).isEmpty()) {
            tag.remove(SITE); return;
        }
        var start=new ChunkPos(tag.getLong(VillageWorkerOrders.SETTLEMENT));
        var data=VillageDevelopmentData.get(level);
        if(VillageRenovationWorker.deferNewBuild(level,start)){tag.remove(SITE);return;}
        if (!data.contains(start) || data.activeBuild(start)!=null || data.renovation(start)!=null || data.projects(start).isEmpty()
                || data.projects(start).get(0).type()!=VillageDevelopmentData.ProjectType.BED
                || data.stock(start,VillageDevelopmentData.Resource.WOOD)<VillageDevelopmentData.BED_WOOD_COST) {
            tag.remove(SITE); return;
        }
        BlockPos site=tag.contains(SITE)?BlockPos.of(tag.getLong(SITE)):null;
        if (site==null || !safe(level,start,site) || v.distanceToSqr(site.getX()+.5,site.getY(),site.getZ()+.5)>1024) {
            tag.remove(SITE);
            // Prefer completed cottage interiors, leaving the central doorway aisle clear.
            for(long raw:data.cottages(start)) {
                BlockPos origin=BlockPos.of(raw);
                for(int z:new int[]{2,3}) {
                    BlockPos p=origin.offset(1,1,z);
                    if(v.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)<=1024 && safe(level,start,p)) {
                        site=p;tag.putLong(SITE,p.asLong());break;
                    }
                }
                if(tag.contains(SITE))break;
            }
            // Bounded local search; no clearing or terraforming.
            for(int i=0;i<16 && !tag.contains(SITE);i++) {
                BlockPos p=v.blockPosition().offset(level.random.nextInt(17)-8,level.random.nextInt(3)-1,level.random.nextInt(17)-8);
                if(safe(level,start,p)) {site=p;tag.putLong(SITE,p.asLong());break;}
            }
            if(!tag.contains(SITE)) return;
        }
        if(v.distanceToSqr(site.getX()+.5,site.getY(),site.getZ()+.5)>9) {
            v.getNavigation().moveTo(site.getX()+.5,site.getY(),site.getZ()+.5,.6);return;
        }
        if(!safe(level,start,site)) {tag.remove(SITE);return;}
        var head=site.east();
        var state=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.EAST);
        // Suppress neighbor updates until both halves exist.
        if(level.setBlock(site,state.setValue(BedBlock.PART,BedPart.FOOT),2)) {
            if(level.setBlock(head,state.setValue(BedBlock.PART,BedPart.HEAD),2)) {
                if(data.completeBed(start)) {
                    VillageConstructionOwnership.get(level).record(start,site);
                    VillageConstructionOwnership.get(level).record(start,head);
                    level.updateNeighborsAt(site,Blocks.RED_BED);
                    level.updateNeighborsAt(head,Blocks.RED_BED);
                    v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                } else {
                    level.setBlockAndUpdate(head,Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(site,Blocks.AIR.defaultBlockState());
                }
            } else level.setBlockAndUpdate(site,Blocks.AIR.defaultBlockState());
        }
        tag.remove(SITE);
    }
    private static boolean safe(ServerLevel level,ChunkPos start,BlockPos site) {
        if(Math.abs((long)site.getX()-start.getMinBlockX()-8)>46
                || Math.abs((long)site.getZ()-start.getMinBlockZ()-8)>46) return false;
        for(BlockPos p:java.util.List.of(site,site.east())) {
            if(VillageRenovationRecovery.inActiveSite(VillageDevelopmentData.get(level),p)
                    || !level.hasChunkAt(p) || level.isOutsideBuildHeight(p.above())
                    || !level.getWorldBorder().isWithinBounds(p)
                    || !level.isEmptyBlock(p) || !level.isEmptyBlock(p.above())
                    || !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP)
                    || !level.getEntities(null,new AABB(p)).isEmpty()) return false;
        }
        return true;
    }
}
