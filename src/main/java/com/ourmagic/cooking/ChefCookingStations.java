package com.ourmagic.cooking;

import com.ourmagic.block.entity.BakingOvenEntity;
import com.ourmagic.block.entity.SmokehouseEntity;
import com.ourmagic.recipe.ModRecipeSerializers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;
import java.util.*;

/** Shared cooking station operations. Caller owns and persists the supplied stacks. */
public final class ChefCookingStations {
    private ChefCookingStations(){}
    public record Station(BlockPos pos, boolean smoking){}
    public static List<Station> discover(ServerLevel level,BlockPos kitchen){
        List<Station> result=new ArrayList<>();
        for(BlockPos p:BlockPos.betweenClosed(kitchen.offset(-8,-3,-8),kitchen.offset(8,3,8))){
            if(!level.hasChunkAt(p))continue;
            BlockEntity entity=level.getBlockEntity(p);
            if(entity instanceof BakingOvenEntity || entity instanceof SmokehouseEntity)
                result.add(new Station(p.immutable(),entity instanceof SmokehouseEntity));
        }
        result.sort(Comparator.comparingDouble((Station s)->s.pos().distSqr(kitchen)).thenComparingLong(s->s.pos().asLong()));
        return List.copyOf(result);
    }
    private static BakingBatch batch(BlockEntity entity){
        if(entity instanceof BakingOvenEntity oven)return oven.batch;
        if(entity instanceof SmokehouseEntity smoke)return smoke.batch;
        return null;
    }
    private static BlockEntity reachable(Villager chef,ServerLevel level,Station station){
        BlockPos p=station.pos();
        if(chef.level()!=level||!level.getServer().isSameThread()||!level.hasChunkAt(p)
                ||chef.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)>6.25)return null;
        BlockEntity entity=level.getBlockEntity(p);
        return station.smoking()?(entity instanceof SmokehouseEntity?entity:null):(entity instanceof BakingOvenEntity?entity:null);
    }
    public static boolean accepts(ServerLevel level,Station station,ItemStack stack){
        if(!level.hasChunkAt(station.pos()))return false;
        BakingBatch b=batch(level.getBlockEntity(station.pos()));
        if(b==null||!b.available())return false;
        SimpleContainer input=new SimpleContainer(stack.copy());
        return station.smoking()?level.getRecipeManager().getRecipeFor(ModRecipeSerializers.SMOKING_TYPE.get(),input,level).isPresent():level.getRecipeManager().getRecipeFor(ModRecipeSerializers.BAKING_TYPE.get(),input,level).isPresent();
    }
    public static boolean start(Villager chef,ServerLevel level,Station station,ItemStack carried){
        BlockEntity entity=reachable(chef,level,station);
        BakingBatch batch=batch(entity);
        if(batch==null||!batch.available()||batch.fuel()<=0||carried.isEmpty()||carried.hasCraftingRemainingItem())return false;
        SimpleContainer input=new SimpleContainer(carried.copy());
        if(station.smoking()){
            var found=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.SMOKING_TYPE.get(),input,level);
            if(found.isEmpty())return false;
            var r=found.get();
            if(!batch.begin(r.getId(),chef.getUUID(),carried.copyWithCount(r.count()),r.getResultItem(level.registryAccess()),r.ticks()))return false;
            carried.shrink(r.count());
        }else{
            var found=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.BAKING_TYPE.get(),input,level);
            if(found.isEmpty())return false;
            var r=found.get();
            if(!batch.begin(r.getId(),chef.getUUID(),carried.copyWithCount(r.count()),r.getResultItem(level.registryAccess()),r.ticks()))return false;
            carried.shrink(r.count());
        }
        entity.setChanged();return true;
    }
    public static boolean fuel(Villager chef,ServerLevel level,Station station,ItemStack carried){
        BlockEntity entity=reachable(chef,level,station);
        BakingBatch batch=batch(entity);
        if(batch==null||carried.isEmpty()||carried.hasCraftingRemainingItem())return false;
        int burn=ForgeHooks.getBurnTime(carried,RecipeType.SMELTING);
        if(!batch.addFuel(burn))return false;
        carried.shrink(1);entity.setChanged();return true;
    }
}
