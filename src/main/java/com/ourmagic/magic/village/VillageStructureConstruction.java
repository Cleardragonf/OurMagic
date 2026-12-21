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
            if(VillageRenovationWorker.deferNewBuild(level,start))return;
            var queue=data.projects(start);
            if(queue.isEmpty())return;
            var type=queue.get(0).type();
            if(VillageConstructionTemplates.steps(type).isEmpty())return;
            if(type!=VillageDevelopmentData.ProjectType.GUARD_TOWER && type!=VillageDevelopmentData.ProjectType.BARRACKS
                && !VillagePerimeter.ringReady(level,data,start))return;
            for(int i=0;i<8;i++) {
                int x=v.getBlockX()+level.random.nextInt(49)-24,z=v.getBlockZ()+level.random.nextInt(49)-24;
                if(!level.hasChunk(x>>4,z>>4)||Math.abs((long)x-start.getMinBlockX()-8)>40||Math.abs((long)z-start.getMinBlockZ()-8)>40)continue;
                BlockPos p=new BlockPos(x,level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z);
                var district=VillagePhaseVPolicy.district(x-start.getMinBlockX()-8,z-start.getMinBlockZ()-8);
                var preferred=switch(type){
                    case COTTAGE,TOWNHOUSE,LARGE_TOWNHOUSE,RESIDENTIAL_HALL -> VillagePhaseVPolicy.District.RESIDENTIAL;
                    case LUMBER_WORKSHOP,MINER_WORKSHOP -> VillagePhaseVPolicy.District.COMMERCE;
                    case FARM -> VillagePhaseVPolicy.District.AGRICULTURE;
                    case WARD_PLATFORM -> VillagePhaseVPolicy.District.MAGIC;
                    default -> district;
                };
                if(i<6&&district!=preferred)continue;
                if(data.wallEligible(start)){
                    int r=VillagePhaseVPolicy.defenseRadius(data.population(start));
                    int w=VillageConstructionTemplates.width(type);
                    int dx=x-start.getMinBlockX()-8,dz=z-start.getMinBlockZ()-8;
                    if(dx<=-r||dz<=-r||dx+w-1>=r||dz+w-1>=r)continue;
                }
                if(i<6&&(type==VillageDevelopmentData.ProjectType.BARRACKS||type==VillageDevelopmentData.ProjectType.GUARD_TOWER)
                    &&Math.max(Math.abs(x-start.getMinBlockX()-8),Math.abs(z-start.getMinBlockZ()-8))<VillagePhaseVPolicy.defenseRadius(data.population(start))/2)continue;
                if(Math.abs((long)p.getX()-start.getMinBlockX()-8)>40
                        || Math.abs((long)p.getZ()-start.getMinBlockZ()-8)>40 || !clearSite(level,p,type,start,data))continue;
                if(data.beginBuild(start,type,p.asLong()))break;
            }
            return;
        }
        BlockPos origin=BlockPos.of(active.origin());
        var step=VillageConstructionTemplates.steps(active.type()).get(active.step());
        BlockPos p=origin.offset(step.offset());
        if(data.constructionConflict(start,new AABB(p))
                    || !level.hasChunkAt(p) || !level.getWorldBorder().isWithinBounds(p) || level.isOutsideBuildHeight(p))return;
        if(v.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)>36) {
            // Approach the exterior at floor level, not an inaccessible roof block.
            VillageRenovationCoordinator.approach(level,v,p);return;
        }
        if(VillageInfrastructureData.get(level).protectedAt(p)||!level.isEmptyBlock(p) || !level.getEntities(null,new AABB(p)).isEmpty()||!step.state().canSurvive(level,p))return;
        if(level.setBlockAndUpdate(p,step.state())) {
            VillageConstructionOwnership.get(level).record(start,p);
            data.advanceBuild(start);
            if(data.activeBuild(start)==null&&active.type()==VillageDevelopmentData.ProjectType.BARRACKS)VillageGuardRoster.registerManaged(level,start,origin.above());
            v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }
    private static boolean clearSite(ServerLevel level,BlockPos origin,VillageDevelopmentData.ProjectType type,ChunkPos start,VillageDevelopmentData data) {
        var infra=VillageInfrastructureData.get(level);
        if(data.constructionConflict(start,new AABB(origin).expandTowards(VillageConstructionTemplates.width(type),VillageConstructionTemplates.height(type)+1,VillageConstructionTemplates.width(type))))return false;
        for(int x=0;x<VillageConstructionTemplates.width(type);x++)for(int z=0;z<VillageConstructionTemplates.width(type);z++) {
            BlockPos p=origin.offset(x,0,z);
            if(!level.hasChunkAt(p) || Math.abs((long)p.getX()-start.getMinBlockX()-8)>44||Math.abs((long)p.getZ()-start.getMinBlockZ()-8)>44|| !level.getWorldBorder().isWithinBounds(p)
                    || infra.protectedAt(p.below())||infra.cell(p.below())!=null|| !level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)
                    || !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP))return false;
            for(int y=0;y<=VillageConstructionTemplates.height(type);y++) {
                BlockPos q=p.above(y);
                if(level.isOutsideBuildHeight(q) || infra.protectedAt(q)||infra.cell(q)!=null|| !level.isEmptyBlock(q)
                        || !level.getEntities(null,new AABB(q)).isEmpty())return false;
            }
        }
        return true;
    }
}
