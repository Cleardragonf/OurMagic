package com.ourmagic.runic;

import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Elemental demand belongs to the complete inscription; no player mana fallback. */
public final class RunicEnergyProfile {
    private RunicEnergyProfile(){}
    public static List<MagicEnergyType> elements(AsuranSpellRecipe recipe){
        var types=new LinkedHashSet<MagicEnergyType>();types.add(recipe.element());
        for(String part:com.ourmagic.magic.SpellRegistry.payloadParts(recipe.recipe())){
            MagicEnergyType type=switch(part){
                case "fire","fireguard"->MagicEnergyType.FIRE;
                case "frost","bubble"->MagicEnergyType.WATER;
                case "lightning","agility","fallguard"->MagicEnergyType.STORM;
                case "heal","regenerate","cleanse"->MagicEnergyType.LIFE;
                case "lifedrain","curse","hex","blind","silence"->MagicEnergyType.DARK;
                case "fortify","bind","gravity","anchor","blastguard"->MagicEnergyType.EARTH;
                case "echo","reflect","missile","reveal","gather"->MagicEnergyType.ARCANE;
                default->null;
            };
            if(type!=null)types.add(type);
        }
        return List.copyOf(types);
    }
    private static double weighted(ItemStack stack,MagicEnergyType type,boolean storage){
        var kind=RunicInscriptions.kind(stack);if(kind==null)return 1;
        double sum=0,weights=0;
        for(var p:kind.pieces(stack)){
            if(p.part()!=RunicPart.RUNIC_FOCUS&&p.part()!=RunicPart.RUNIC_CHANNEL)continue;
            var stats=RunicMaterialStats.of(p.metal());int weight=p.part()==RunicPart.RUNIC_FOCUS?2:1;
            boolean affinity=stats.affinity().equals(type.serializedName());
            double factor=storage?(.85+stats.capacity()*.035)*(affinity?1.2:1): (1.15-stats.efficiency()*.035)*(affinity?.85:1);
            sum+=factor*weight;weights+=weight;
        }
        return weights==0?1:sum/weights;
    }
    public static Map<MagicEnergyType,Integer> costs(ItemStack stack,AsuranSpellRecipe recipe){
        var types=elements(recipe);var result=new EnumMap<MagicEnergyType,Integer>(MagicEnergyType.class);
        for(var type:types){
            int base=(int)Math.ceil(recipe.cost()/(double)types.size());
            result.put(type,Math.max(1,(int)Math.ceil(base*weighted(stack,type,false))));
        }
        return result;
    }
    public static int reservoir(ItemStack stack,AsuranSpellRecipe recipe,MagicEnergyType type){
        var costs=costs(stack,recipe);if(!costs.containsKey(type))return 0;
        return Math.max(costs.get(type)*3,(int)Math.ceil(recipe.reservoir()/(double)costs.size()*weighted(stack,type,true)));
    }
    public static Map<MagicEnergyType,Integer> awakening(ItemStack stack,AsuranSpellRecipe recipe){
        var result=new EnumMap<MagicEnergyType,Integer>(MagicEnergyType.class);var types=elements(recipe);
        for(var type:types)result.put(type,Math.max(1,(int)Math.ceil(recipe.awakening()/(double)types.size()*weighted(stack,type,false))));
        return result;
    }
    public static int percent(ItemStack stack,AsuranSpellRecipe recipe){
        int percent=100;
        for(var type:elements(recipe)){
            int max=RunicInscriptions.maxCharge(stack,type);
            percent=Math.min(percent,max<=0?0:(int)(RunicInscriptions.charge(stack,type)*100L/max));
        }
        return percent;
    }
}
