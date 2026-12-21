package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageInfrastructureExecutor {
    private static final Map<ServerLevel,Map<Long,Long>> LAST=new WeakHashMap<>();
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event){
        if(!(event.getEntity() instanceof Villager v)||!(v.level() instanceof ServerLevel l)||v.tickCount%40!=0
            ||v.isBaby()||!v.isAlive()||v.isSleeping()||v.isTrading()
            ||v.getVillagerData().getProfession()!=com.ourmagic.registry.ModVillagers.BUILDER.get()
            ||VillageWorkerOrders.current(v,l.getGameTime())!=VillageDevelopmentData.Work.INFRASTRUCTURE
            ||!l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)||l.getRaidAt(v.blockPosition())!=null
            ||!l.getEntitiesOfClass(Monster.class,v.getBoundingBox().inflate(12),Monster::isAlive).isEmpty())return;
        var start=new ChunkPos(v.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT));
        var data=VillageDevelopmentData.get(l);var infra=VillageInfrastructureData.get(l);
        if(!data.contains(start)||data.activeBuild(start)!=null||data.renovation(start)!=null)return;
        var t=infra.next(start);if(t==null)return;BlockPos p=t.pos();
        if(!l.hasChunkAt(p))return;
        if(!VillageInfrastructurePlanner.safe(l,data,infra,start,p)){infra.cancelBatch(start);return;}
        var actual=l.getBlockState(p);var cell=infra.cell(p);
        if(!t.expected().equals(VillageInfrastructureData.blockId(actual))
            ||(!actual.isAir()&&!(t.kind().road()&&VillageInfrastructurePlanner.natural(actual))
                 &&!(cell!=null&&cell.settlement()==start.toLong()&&cell.kind().matches(actual)))){
            infra.cancelBatch(start);return;
        }
        if(l.getRaidAt(p)!=null||!l.getEntitiesOfClass(Monster.class,new AABB(p).inflate(12),Monster::isAlive).isEmpty())return;
        var last=LAST.computeIfAbsent(l,k->new HashMap<>());
        if(l.getGameTime()-last.getOrDefault(start.toLong(),-40L)<40)return;
        if(v.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)>25){
            VillageRenovationCoordinator.approach(l,v,p);
            if(VillageRenovationNavigation.workStalled(l,v)){infra.cancelBatch(start);VillageRenovationNavigation.clearWork(l,v);}
            return;
        }
        if(!l.getEntities(null,new AABB(p)).isEmpty())return;
        var state=t.kind().state();
        if(!state.canSurvive(l,p)){infra.cancelBatch(start);return;}
        if(!data.consume(start,t.kind().wood,t.kind().stone))return;
        if(t.kind()==VillageInfrastructureData.Kind.ARCANE_LAMP
            &&!com.ourmagic.magic.ward.WorldWards.supplyVillageGuardian(l,p,p,25)){
            refund(data,start,t);infra.cancelBatch(start);return;
        }
        if(!l.setBlockAndUpdate(p,state)){refund(data,start,t);infra.cancelBatch(start);return;}
        VillageConstructionOwnership.get(l).record(start,p);infra.complete(start,t);
        VillageRenovationNavigation.clearWork(l,v);
        last.put(start.toLong(),l.getGameTime());v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }
    private static void refund(VillageDevelopmentData d,ChunkPos s,VillageInfrastructureData.Task t){
        d.deposit(s,VillageDevelopmentData.Resource.WOOD,t.kind().wood);
        d.deposit(s,VillageDevelopmentData.Resource.STONE,t.kind().stone);
    }
}
