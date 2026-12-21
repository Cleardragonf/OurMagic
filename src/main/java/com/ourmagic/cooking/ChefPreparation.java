package com.ourmagic.cooking;

import com.ourmagic.block.entity.PreparationCounterEntity;
import com.ourmagic.recipe.ModRecipeSerializers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import java.util.*;

/** Server-side timed preparation; player edits invalidate the current batch. */
public final class ChefPreparation {
    private ChefPreparation(){}
    private record Work(BlockPos pos, net.minecraft.resources.ResourceLocation recipe, List<ItemStack> inputs, long lastTick, int steps){}
    private static final Map<Villager,Work> work=new WeakHashMap<>();
    public static boolean work(Villager chef,ServerLevel level,PreparationCounterEntity counter){
        var handler=counter.ingredients();
        SimpleContainer input=new SimpleContainer(9);
        List<ItemStack> snapshot=new ArrayList<>();
        for(int i=0;i<9;i++){ItemStack s=handler.getStackInSlot(i).copy();snapshot.add(s);input.setItem(i,s.copy());}
        var found=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.PREPARATION_TYPE.get(),input,level);
        if(found.isEmpty()){work.remove(chef);return false;}
        var recipe=found.get();
        // Do not consume recipes with container remainders until remainder routing exists.
        for(ItemStack s:snapshot)if(!s.isEmpty()&&s.hasCraftingRemainingItem()){work.remove(chef);return true;}
        long now=level.getGameTime();
        Work previous=work.get(chef);
        boolean same=previous!=null&&previous.pos().equals(counter.getBlockPos())&&previous.recipe().equals(recipe.getId())
                &&now-previous.lastTick()<=25&&now>previous.lastTick();
        if(same)for(int i=0;i<9;i++)if(!ItemStack.matches(previous.inputs().get(i),snapshot.get(i))){same=false;break;}
        int steps=same?previous.steps()+1:1;
        chef.getNavigation().stop();
        chef.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        chef.getLookControl().setLookAt(counter.getBlockPos().getX()+.5,counter.getBlockPos().getY()+.5,counter.getBlockPos().getZ()+.5);
        chef.swing(InteractionHand.MAIN_HAND);
        if(steps<5){work.put(chef,new Work(counter.getBlockPos().immutable(),recipe.getId(),snapshot,now,steps));return true;}
        int[] slots=recipe.findMatchingSlots(input);
        ItemStack output=recipe.assemble(input,level.registryAccess());
        if(slots==null||output.isEmpty()){work.remove(chef);return true;}
        // Server tick is sequential; validate live stacks immediately before mutation.
        for(int i=0;i<9;i++)if(!ItemStack.matches(handler.getStackInSlot(i),snapshot.get(i))){work.remove(chef);return true;}
        // Keep output in the counter only if it fits an input slot that will become empty.
        int destination=-1;
        for(int slot:slots)if(snapshot.get(slot).getCount()==1){destination=slot;break;}
        if(destination<0){work.remove(chef);return true;}
        for(int slot:slots)handler.extractItem(slot,1,false);
        ChefCargo.save(chef,List.of(output.copy()));
        chef.getPersistentData().putBoolean("OurMagicPreparedCargo",true);
        work.remove(chef);
        return true;
    }
}
