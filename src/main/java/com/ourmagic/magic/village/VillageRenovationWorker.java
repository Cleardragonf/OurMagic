package com.ourmagic.magic.village;

import com.ourmagic.registry.ModVillagers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;
import java.util.HashMap;

@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageRenovationWorker {
    private VillageRenovationWorker() {}
    private static final WeakHashMap<ServerLevel,HashMap<Long,Long>> LAST=new WeakHashMap<>();
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if(!(event.getEntity() instanceof Villager v)||!(v.level() instanceof ServerLevel level)
            ||v.tickCount%40!=0||!v.isAlive()||v.isBaby()||v.isSleeping()||v.isTrading()
            ||v.getVillagerData().getProfession()!=ModVillagers.BUILDER.get()
            ||VillageWorkerOrders.current(v,level.getGameTime())!=VillageDevelopmentData.Work.BUILD
            ||!v.getPersistentData().contains(VillageWorkerOrders.SETTLEMENT)
            ||!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
            ||level.getRaidAt(v.blockPosition())!=null
            ||!level.getEntitiesOfClass(Monster.class,v.getBoundingBox().inflate(12),Monster::isAlive).isEmpty())return;
        var start=new ChunkPos(v.getPersistentData().getLong(VillageWorkerOrders.SETTLEMENT));
        var data=VillageDevelopmentData.get(level);
        if(!data.contains(start)||data.activeBuild(start)!=null)return;
        var ticks=LAST.computeIfAbsent(level,k->new HashMap<>());
        long now=level.getGameTime();
        if(now-ticks.getOrDefault(start.toLong(),now-40)<40)return;
        ticks.put(start.toLong(),now);
        if(data.renovation(start)==null) {
            var result=VillageRenovationInitialization.prepare(level,start);
            if(result==VillageRenovationInitialization.Result.NEEDS_ACCOMMODATION)
                data.preferredHousingUpgrade(start).ifPresent(u->VillageEmergencyAccommodation.buildOne(level,start,u,v));
            return;
        }
        VillageRenovationCoordinator.step(level,start,v);
    }
}
