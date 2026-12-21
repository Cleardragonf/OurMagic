package com.ourmagic.cooking;

import com.ourmagic.block.entity.PantryStorageEntity;
import com.ourmagic.block.entity.PreparationCounterEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.entity.item.ItemEntity;
import java.util.*;

/** Dedicated cargo saved in Forge entity persistent data, separate from vanilla food inventory. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class ChefCargo {
    private static final String KEY="OurMagicChefCargo";
    private ChefCargo(){}
    static List<ItemStack> read(Villager v){
        List<ItemStack> result=new ArrayList<>();
        ListTag tags=v.getPersistentData().getList(KEY,10);
        for(int i=0;i<tags.size();i++){ItemStack s=ItemStack.of(tags.getCompound(i));if(!s.isEmpty())result.add(s);}
        return result;
    }
    static void save(Villager v,List<ItemStack> cargo){
        ListTag tags=new ListTag();
        for(ItemStack s:cargo)if(!s.isEmpty())tags.add(s.save(new CompoundTag()));
        if(tags.isEmpty())v.getPersistentData().remove(KEY);else v.getPersistentData().put(KEY,tags);
    }
    public static boolean has(Villager v){return !read(v).isEmpty();}
    public static boolean collect(Villager v,ServerLevel level,ChefPantryService.Selection selection,BlockPos target){
        if(!level.getServer().isSameThread()||v.distanceToSqr(target.getX()+.5,target.getY()+.5,target.getZ()+.5)>6.25)return false;
        if(!(level.getBlockEntity(target) instanceof PantryStorageEntity pantry))return false;
        List<ItemStack> cargo=read(v);
        var allocations=selection.recipe().ingredients().stream().filter(a->selection.sources().get(a.sourceSlot()).pos().equals(target)).toList();
        if(allocations.isEmpty()||cargo.size()+allocations.size()>9)return false;
        for(var a:allocations){
            var source=selection.sources().get(a.sourceSlot());
            if(source.slot()<0||source.slot()>=pantry.slots())return false;
            ItemStack current=pantry.slot(source.slot());
            if(!ItemStack.isSameItemSameTags(current,source.snapshot())||current.getCount()<a.count())return false;
        }
        for(var a:allocations){
            var source=selection.sources().get(a.sourceSlot());
            ItemStack taken=pantry.extractExact(source.slot(),source.snapshot(),a.count());
            if(!taken.isEmpty())cargo.add(taken);
        }
        save(v,cargo);return true;
    }
    /** Deliver only into an empty counter, one ingredient per slot. Partial cargo is retained if blocked. */
    public static boolean deliver(Villager v,PreparationCounterEntity counter){
        if(v.level().isClientSide||counter.isRemoved()||v.distanceToSqr(counter.getBlockPos().getX()+.5,counter.getBlockPos().getY()+.5,counter.getBlockPos().getZ()+.5)>6.25)return false;
        var handler=counter.ingredients();
        for(int i=0;i<9;i++)if(!handler.getStackInSlot(i).isEmpty())return false;
        List<ItemStack> cargo=read(v);
        int total=cargo.stream().mapToInt(ItemStack::getCount).sum();
        if(total>9)return false;
        int slot=0;
        for(ItemStack stack:cargo)for(int i=0;i<stack.getCount();i++)handler.setStackInSlot(slot++,stack.copyWithCount(1));
        save(v,List.of());return true;
    }
    @SubscribeEvent
    public static void drops(LivingDropsEvent event){
        if(!(event.getEntity() instanceof Villager v)||v.level().isClientSide)return;
        for(ItemStack stack:read(v))event.getDrops().add(new ItemEntity(v.level(),v.getX(),v.getY(),v.getZ(),stack));
        save(v,List.of());
        for(String key:List.of("OurMagicChefFuel","OurMagicChefMeal")){
            ItemStack extra=ItemStack.of(v.getPersistentData().getCompound(key));
            if(!extra.isEmpty())event.getDrops().add(new ItemEntity(v.level(),v.getX(),v.getY(),v.getZ(),extra));
            v.getPersistentData().remove(key);
        }
    }
}
