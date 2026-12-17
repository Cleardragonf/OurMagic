package com.ourmagic.runic;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
public final class RunicAssemblyEntity extends BlockEntity {
    private RunicAssembly kind=RunicAssembly.BLADE;
    private final Map<String,ItemStack> parts=new LinkedHashMap<>();
    public RunicAssemblyEntity(BlockPos p,BlockState s){super(ModBlockEntities.RUNIC_ASSEMBLY.get(),p,s);}
    private void give(Player p,ItemStack s){if(!s.isEmpty()&&!p.getInventory().add(s))p.drop(s,false);}
    public String interact(Player player,ItemStack held){
        if(held.isEmpty()){
            if(player.isShiftKeyDown()){
                if(!parts.isEmpty()){String last=null;for(String key:parts.keySet())last=key;give(player,parts.remove(last));setChanged();return "Removed "+last;}
                kind=RunicAssembly.values()[(kind.ordinal()+1)%RunicAssembly.values().length];setChanged();return "Blueprint: "+kind.id;
            }
            ItemStack output=kind.assemble(parts);
            if(!output.isEmpty()){parts.clear();give(player,output);setChanged();return "Assembled "+kind.id;}
            return "Blueprint "+kind.id+" | Missing: "+kind.slots.stream().filter(s->!parts.containsKey(s.name())).map(RunicAssembly.Slot::name).toList();
        }
        for(var slot:kind.slots)if(!parts.containsKey(slot.name())&&slot.accepts(held)){
            ItemStack piece=held.copy();piece.setCount(1);parts.put(slot.name(),piece);held.shrink(1);setChanged();return "Installed "+slot.name();
        }
        return "No matching empty slot for "+kind.id;
    }
    public void dropParts(){if(level!=null)for(var p:parts.values())Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),p);parts.clear();}
    @Override public void load(CompoundTag tag){
        super.load(tag);try{kind=RunicAssembly.valueOf(tag.getString("Blueprint"));}catch(IllegalArgumentException e){kind=RunicAssembly.BLADE;}
        parts.clear();var data=tag.getCompound("Parts");
        for(var slot:kind.slots){var stack=ItemStack.of(data.getCompound(slot.name()));if(slot.accepts(stack)){stack.setCount(1);parts.put(slot.name(),stack);}}
    }
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putString("Blueprint",kind.name());var data=new CompoundTag();
        parts.forEach((key,stack)->data.put(key,stack.save(new CompoundTag())));tag.put("Parts",data);
    }
}
