package com.ourmagic.runic;

import com.ourmagic.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

/** Manufacturing resources, never intact fused components. */
public record RunicRecovery(Map<MoltenMetals,Integer> metals, List<ItemStack> fabrics) {
    public static RunicRecovery of(ItemStack stack){
        for(var kind:RunicAssembly.values()){
            if(!stack.is(ModItems.RUNIC_EQUIPMENT.get(kind).get())||!kind.valid(stack))continue;
            Map<MoltenMetals,Integer> metals=new EnumMap<>(MoltenMetals.class);
            List<ItemStack> fabrics=new ArrayList<>();
            collect(kind,stack,metals,fabrics);
            return new RunicRecovery(Map.copyOf(metals),List.copyOf(fabrics));
        }
        if(stack.is(ModItems.RUNIC_COMPONENT.get())&&stack.hasTag()){
            var part=RunicPart.read(stack.getTag().getString("Part"));
            var metal=MoltenMetals.byId(stack.getTag().getString("Material"));
            if(part!=null&&metal!=null)return new RunicRecovery(Map.of(metal,part.amount),List.of());
        }
        return null;
    }
    private static void collect(RunicAssembly kind,ItemStack stack,Map<MoltenMetals,Integer> metals,List<ItemStack> fabrics){
        var data=stack.getTag().getCompound("Components");
        for(var slot:kind.slots){
            var piece=ItemStack.of(data.getCompound(slot.name()));
            if(piece.isEmpty())continue;
            if(slot.organic()){piece.setCount(1);fabrics.add(piece);}
            else if(slot.soft()){
                // Preserve original processed fabric identity (and legacy leather), not catalyst ingredients.
                ItemStack material=piece.is(Items.LEATHER)?new ItemStack(Items.LEATHER):RunicSoftMaterial.read(piece).create();
                fabrics.add(material);
            }else if(slot.type().startsWith("@")){
                collect(RunicAssembly.valueOf(slot.type().substring(1)),piece,metals,fabrics);
            }else{
                var part=RunicPart.read(piece.getTag().getString("Part"));
                var metal=MoltenMetals.byId(piece.getTag().getString("Material"));
                metals.merge(metal,part.amount,Integer::sum);
            }
        }
    }
    public int volume(){return metals.values().stream().mapToInt(Integer::intValue).sum();}
    public int temperature(){return metals.keySet().stream().mapToInt(m->m.meltingPoint).max().orElse(20);}
    public Map<MoltenMetals,Integer> repairMetals(int damage,int max){
        Map<MoltenMetals,Integer> result=new EnumMap<>(MoltenMetals.class);
        metals.forEach((m,n)->result.put(m,proportional(n,damage,max)));
        return result;
    }
    private static int proportional(int n,int damage,int max){
        return Math.max(1,(int)(((long)n*Math.min(damage,max)+max-1)/max));
    }
    public List<ItemStack> repairFabrics(int damage,int max){
        List<ItemStack> grouped=new ArrayList<>();
        for(var material:fabrics){
            var match=grouped.stream().filter(s->ItemStack.isSameItemSameTags(s,material)).findFirst();
            if(match.isPresent())match.get().grow(1);else grouped.add(material.copy());
        }
        for(var s:grouped)s.setCount(proportional(s.getCount(),damage,max));
        return grouped;
    }
}
