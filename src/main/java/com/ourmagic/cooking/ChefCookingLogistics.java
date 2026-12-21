package com.ourmagic.cooking;

import com.ourmagic.block.entity.PantryStorageEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Routes chef-produced cargo to a compatible pre-fueled station or pantry. */
public final class ChefCookingLogistics {
    private ChefCookingLogistics(){}
    private static final String PREPARED="OurMagicPreparedCargo";
    public static boolean tick(Villager chef,ServerLevel level,BlockPos kitchen){
        if(!chef.getPersistentData().getBoolean(PREPARED))return false;
        List<ItemStack> cargo=ChefCargo.read(chef);
        if(cargo.isEmpty()){chef.getPersistentData().remove(PREPARED);return false;}
        ItemStack stack=cargo.get(0);
        for(var station:ChefCookingStations.discover(level,kitchen)){
            if(!ChefCookingStations.accepts(level,station,stack))continue;
            var entity=level.getBlockEntity(station.pos());
            int fuel=entity instanceof com.ourmagic.block.entity.BakingOvenEntity oven?oven.batch.fuel():
                entity instanceof com.ourmagic.block.entity.SmokehouseEntity smoke?smoke.batch.fuel():0;
            if(fuel<=0){if(ChefVillageService.refuel(chef,level,kitchen,station))return true;continue;}
            if(!near(chef,station.pos())){walk(chef,station.pos());return true;}
            if(ChefCookingStations.start(chef,level,station,stack)){ChefCargo.save(chef,cargo);return true;}
        }
        // No ready station: store the intermediate or finished preparation without losing it.
        List<BlockPos> pantries=new ArrayList<>();
        for(BlockPos p:BlockPos.betweenClosed(kitchen.offset(-8,-3,-8),kitchen.offset(8,3,8))){
            if(!level.hasChunkAt(p)||!(level.getBlockEntity(p) instanceof PantryStorageEntity pantry))continue;
            for(int i=0;i<pantry.slots();i++){
                ItemStack existing=pantry.slot(i);
                if(existing.isEmpty()||(ItemStack.isSameItemSameTags(existing,stack)&&existing.getCount()<existing.getMaxStackSize())){
                    pantries.add(p.immutable());break;
                }
            }
        }
        pantries.sort(Comparator.comparingDouble(p->p.distSqr(kitchen)));
        if(pantries.isEmpty())return true;
        BlockPos target=pantries.get(0);
        if(!near(chef,target)){walk(chef,target);return true;}
        if(level.getBlockEntity(target) instanceof PantryStorageEntity pantry){
            stack.shrink(pantry.insert(stack,true));ChefCargo.save(chef,cargo);
        }
        return true;
    }
    private static boolean near(Villager v,BlockPos p){return v.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<=6.25;}
    private static void walk(Villager v,BlockPos p){v.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(p,0.5F,2));}
}
