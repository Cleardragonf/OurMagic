package com.ourmagic.magic.village;

import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Places one planned block per worker interval; obstruction pauses rather than demolishes. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageStructureConstruction {
    private VillageStructureConstruction() {}
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if(!(event.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel level)
                || v.tickCount%40!=0 || v.isBaby() || !v.isAlive() || v.isSleeping() || v.isTrading()
                || v.getVillagerData().getProfession()!=ModVillagers.BUILDER.get()
                || VillageWorkerOrders.current(v,level.getGameTime())!=VillageDevelopmentData.Work.BUILD
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                || level.getRaidAt(v.blockPosition())!=null
                || !level.getEntitiesOfClass(Monster.class,v.getBoundingBox().inflate(12),Monster::isAlive).isEmpty())return;
        var tag=v.getPersistentData();
        if(!tag.contains(VillageWorkerOrders.SETTLEMENT))return;
        var start=new ChunkPos(tag.getLong(VillageWorkerOrders.SETTLEMENT));
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start)||data.renovation(start)!=null)return;
        var active=data.activeBuild(start);
        if(active==null) {
            // Give an eligible renovation first refusal regardless of Forge subscriber order.
            if(data.housingShortage(start)>0&&data.preferredHousingUpgrade(start).isPresent()) {
                var result=VillageRenovationInitialization.prepare(level,start);
                if(result==VillageRenovationInitialization.Result.PREPARED||data.renovation(start)!=null)return;
            }
            var queue=data.projects(start);
            if(queue.isEmpty())return;
            var type=queue.get(0).type();
            if(VillageConstructionTemplates.steps(type).isEmpty())return;
            for(int i=0;i<8;i++) {
                BlockPos p=v.blockPosition().offset(level.random.nextInt(25)-12,0,level.random.nextInt(25)-12);
                if(Math.abs((long)p.getX()-start.getMinBlockX()-8)>40
                        || Math.abs((long)p.getZ()-start.getMinBlockZ()-8)>40 || !clearSite(level,p,type))continue;
                if(data.beginBuild(start,type,p.asLong()))break;
            }
            return;
        }
        BlockPos origin=BlockPos.of(active.origin());
        var step=VillageConstructionTemplates.steps(active.type()).get(active.step());
        BlockPos p=origin.offset(step.offset());
        if(VillageRenovationRecovery.inActiveSite(VillageDevelopmentData.get(level),p)
                    || !level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p) || level.isOutsideBuildHeight(p))return;
        if(v.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)>36) {
            // Approach the exterior at floor level, not an inaccessible roof block.
            v.getNavigation().moveTo(origin.getX()+2.5,origin.getY()+1,origin.getZ()-1.5,.6);return;
        }
        if(!level.isEmptyBlock(p) || !level.getEntities(null,new AABB(p)).isEmpty())return;
        if(level.setBlockAndUpdate(p,step.state())) {
            VillageConstructionOwnership.get(level).record(start,p);
            data.advanceBuild(start);
            v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }
    private static boolean clearSite(ServerLevel level,BlockPos origin,VillageDevelopmentData.ProjectType type) {
        for(int x=0;x<VillageConstructionTemplates.width(type);x++)for(int z=0;z<VillageConstructionTemplates.width(type);z++) {
            BlockPos p=origin.offset(x,0,z);
            if(!level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p)
                    || !level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)
                    || !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP))return false;
            for(int y=0;y<=VillageConstructionTemplates.height(type);y++) {
                BlockPos q=p.above(y);
                if(level.isOutsideBuildHeight(q) || !level.isEmptyBlock(q)
                        || !level.getEntities(null,new AABB(q)).isEmpty())return false;
            }
        }
        return true;
    }
}
