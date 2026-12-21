package com.ourmagic.cooking;

import com.ourmagic.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import java.util.*;

/** Physical fuel delivery, owned output retrieval and conservative village meal sharing. */
public final class ChefVillageService {
    private ChefVillageService(){}
    private static final String FUEL="OurMagicChefFuel";
    private static final String MEAL="OurMagicChefMeal";
    private static final String PREPARED="OurMagicPreparedCargo";
    private static BakingBatch batch(ServerLevel l,ChefCookingStations.Station s){
        var e=l.getBlockEntity(s.pos());
        return e instanceof BakingOvenEntity o?o.batch:e instanceof SmokehouseEntity o?o.batch:null;
    }
    private static boolean near(Villager v,BlockPos p){return v.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<=6.25;}
    private static void walk(Villager v,BlockPos p){v.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(p,.5F,2));}
    public static boolean refuel(Villager v,ServerLevel l,BlockPos kitchen,ChefCookingStations.Station station){
        ItemStack fuel=ItemStack.of(v.getPersistentData().getCompound(FUEL));
        if(!fuel.isEmpty()){
            if(!near(v,station.pos())){walk(v,station.pos());return true;}
            if(ChefCookingStations.fuel(v,l,station,fuel)){
                v.getPersistentData().remove(FUEL);return true;
            }
            return false;
        }
        for(var source:ChefPantryService.discover(l,kitchen)){
            ItemStack s=source.snapshot();
            if(s.hasCraftingRemainingItem()||ForgeHooks.getBurnTime(s,RecipeType.SMELTING)<=0)continue;
            if(!near(v,source.pos())){walk(v,source.pos());return true;}
            if(l.getBlockEntity(source.pos()) instanceof PantryStorageEntity p){
                ItemStack taken=p.extractExact(source.slot(),s,1);
                if(!taken.isEmpty()){v.getPersistentData().put(FUEL,taken.save(new net.minecraft.nbt.CompoundTag()));return true;}
            }
        }
        return false;
    }
    public static boolean tick(Villager v,ServerLevel l,BlockPos kitchen){
        if(ChefCargo.has(v))return false;
        for(var s:ChefCookingStations.discover(l,kitchen)){
            BakingBatch b=batch(l,s);
            if(b==null||!v.getUUID().equals(b.owner()))continue;
            if(!b.peekOutput().isEmpty()){
                if(!near(v,s.pos())){walk(v,s.pos());return true;}
                ChefCargo.save(v,List.of(b.takeOutput()));l.getBlockEntity(s.pos()).setChanged();
                v.getPersistentData().putBoolean(PREPARED,true);
                return true;
            }
            if(b.active()&&b.fuel()==0&&refuel(v,l,kitchen,s))return true;
        }
        // Share only vanilla breeding-compatible foods; custom meals remain available in pantry.
        ItemStack meal=ItemStack.of(v.getPersistentData().getCompound(MEAL));
        if(meal.isEmpty() && (v.tickCount+v.getId())%200!=0)return false;
        var residents=l.getEntitiesOfClass(Villager.class,new AABB(kitchen).inflate(12),r->r!=v&&!r.isBaby()&&r.isAlive()&&!r.isSleeping());
        residents.removeIf(r->r.getBrain().getMemory(MemoryModuleType.HOME).filter(h->h.dimension().equals(l.dimension())&&h.pos().distSqr(kitchen)<=144).isEmpty()
            ||r.getPersistentData().getLong("OurMagicLastMealDay")==l.getDayTime()/24000+1);
        residents.sort(Comparator.comparingDouble(r->r.distanceToSqr(v)));
        if(residents.isEmpty())return false;
        Villager resident=residents.get(0);
        if(meal.isEmpty()){
            for(var source:ChefPantryService.discover(l,kitchen)){
                ItemStack s=source.snapshot();
                if(!s.is(net.minecraft.world.item.Items.BREAD)||s.getCount()<=3)continue;
                if(!near(v,source.pos())){walk(v,source.pos());return true;}
                if(l.getBlockEntity(source.pos()) instanceof PantryStorageEntity p){
                    meal=p.extractExact(source.slot(),s,1);
                    if(!meal.isEmpty()){v.getPersistentData().put(MEAL,meal.save(new net.minecraft.nbt.CompoundTag()));return true;}
                }
            }
            return false;
        }
        if(v.distanceToSqr(resident)>6.25){walk(v,resident.blockPosition());return true;}
        ItemStack remaining=resident.getInventory().addItem(meal);
        if(remaining.isEmpty()){
            resident.getPersistentData().putLong("OurMagicLastMealDay",l.getDayTime()/24000+1);
            v.getPersistentData().remove(MEAL);
        }else v.getPersistentData().put(MEAL,remaining.save(new net.minecraft.nbt.CompoundTag()));
        return true;
    }
}
