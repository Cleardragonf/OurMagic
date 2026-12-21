package com.ourmagic.cooking;

import com.ourmagic.registry.ModVillagers;
import com.ourmagic.block.entity.PreparationCounterEntity;
import com.ourmagic.block.entity.PantryStorageEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Physical pantry collection with persistent villager cargo. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class ChefKitchenNavigation {
    private static final Map<Villager,Trip> trips = new WeakHashMap<>();
    private enum Stage { PANTRY, COUNTER }
    private static final class Trip {
        final BlockPos kitchen;
        final List<BlockPos> stops;
        final ChefPantryService.Selection selection;
        int index;
        int attempts;
        Stage stage=Stage.PANTRY;
        Trip(BlockPos kitchen,List<BlockPos> stops,ChefPantryService.Selection selection){this.kitchen=kitchen;this.stops=stops;this.selection=selection;}
    }
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager chef) || !(chef.level() instanceof ServerLevel level)) return;
        if ((chef.tickCount + chef.getId()) % 20 != 0) return;
        long day=level.getDayTime()%24000;
        var job=chef.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (chef.getVillagerData().getProfession()!=ModVillagers.CHEF.get() || chef.isBaby()
                || day<2000 || day>=9000 || chef.isSleeping() || chef.isInWater()
                || chef.getLastHurtByMob()!=null || job.isEmpty() || !job.get().dimension().equals(level.dimension())) {
            trips.remove(chef); return;
        }
        BlockPos kitchen=job.get().pos();
        if (!level.hasChunkAt(kitchen) || !(level.getBlockEntity(kitchen) instanceof PreparationCounterEntity)
                || chef.distanceToSqr(kitchen.getX()+.5,kitchen.getY()+.5,kitchen.getZ()+.5)>256) {
            trips.remove(chef);return;
        }
        Trip trip=trips.get(chef);
        if(trip==null && ChefVillageService.tick(chef,level,kitchen)) return;
        if(trip==null && ChefCookingLogistics.tick(chef,level,kitchen)) return;
        if (trip==null && !ChefCargo.has(chef) && near(chef,kitchen)) {
            if (ChefPreparation.work(chef,level,(PreparationCounterEntity)level.getBlockEntity(kitchen))) return;
        }
        if (trip==null && ChefCargo.has(chef)) {
            if(near(chef,kitchen)) ChefCargo.deliver(chef,(PreparationCounterEntity)level.getBlockEntity(kitchen));
            else chef.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new net.minecraft.world.entity.ai.memory.WalkTarget(kitchen,0.5F,2));
            return;
        }
        if (trip==null) {
            if ((chef.tickCount+chef.getId())%200!=0 || !near(chef,kitchen)) return;
            var plans=ChefPantryService.plan(level,kitchen);
            if(plans.isEmpty())return;
            var selection=plans.get(0);
            List<BlockPos> stops=selection.recipe().ingredients().stream()
                    .map(a->selection.sources().get(a.sourceSlot()).pos()).distinct().toList();
            if(stops.isEmpty())return;
            trip=new Trip(kitchen,stops,selection);trips.put(chef,trip);
        }
        if(!trip.kitchen.equals(kitchen)||++trip.attempts>45){trips.remove(chef);return;}
        BlockPos target=trip.stage==Stage.PANTRY?trip.stops.get(trip.index):kitchen;
        if(!level.hasChunkAt(target)||(trip.stage==Stage.PANTRY && !(level.getBlockEntity(target) instanceof PantryStorageEntity))){
            trips.remove(chef);return;
        }
        if(near(chef,target)){
            chef.getNavigation().stop();
            if(trip.stage==Stage.COUNTER){ChefCargo.deliver(chef,(PreparationCounterEntity)level.getBlockEntity(kitchen));trips.remove(chef);return;}
            if(!ChefCargo.collect(chef,level,trip.selection,target)){trips.remove(chef);return;}
            if(++trip.index>=trip.stops.size())trip.stage=Stage.COUNTER;
            return;
        }
        // Use vanilla walk-target memory so the villager brain retains movement ownership.
        chef.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                new net.minecraft.world.entity.ai.memory.WalkTarget(target,0.5F,2));
    }
    private static boolean near(Villager chef,BlockPos p){
        return chef.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<=6.25;
    }
}
