package com.ourmagic.runic;

import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.Locale;

/** Initial rune catalogue. Costs and effects are intentionally separate from physical material stats. */
public enum RunicRune {
    FLAME(MagicEnergyType.FIRE,12,1,Items.BLAZE_POWDER,600, "weapon"),
    GUARD(MagicEnergyType.EARTH,10,1,Items.IRON_INGOT,500,"defense"),
    CURRENT(MagicEnergyType.WATER,10,1,Items.PRISMARINE_SHARD,500,"defense"),
    VITALITY(MagicEnergyType.LIFE,12,1,Items.GHAST_TEAR,600,"defense"),
    SURGE(MagicEnergyType.STORM,16,2,Items.REDSTONE,900,"weapon"),
    SHADOW(MagicEnergyType.DARK,16,2,Items.ECHO_SHARD,900,"defense"),
    RESONANCE(MagicEnergyType.ARCANE,8,1,Items.AMETHYST_SHARD,400,"all"),
    EXCAVATION(MagicEnergyType.EARTH,12,1,Items.FLINT,600,"tool");
    public final String id;
    public final MagicEnergyType element;
    public final int capacity,tier,energy;
    public final Item catalyst;
    private final String category;
    RunicRune(MagicEnergyType element,int capacity,int tier,Item catalyst,int energy,String category){
        this.id=name().toLowerCase(Locale.ROOT);this.element=element;this.capacity=capacity;
        this.tier=tier;this.catalyst=catalyst;this.energy=energy;this.category=category;
    }
    public String asuran(){return switch(this){
        case FLAME->"PHEYEER";case GUARD->"KAEL";case CURRENT->"VAEL";case VITALITY->"VYRA";
        case SURGE->"SYRAETH";case SHADOW->"NOXAR";case RESONANCE->"AETHYR";case EXCAVATION->"THARAK";
    };}
    public boolean accepts(RunicAssembly kind){
        if(kind==RunicAssembly.BLADE||kind==RunicAssembly.HILT)return false;
        return switch(category){
            case "weapon" -> kind.weapon()||kind==RunicAssembly.ARROW||kind==RunicAssembly.BOW;
            case "tool" -> kind.tool();
            case "defense" -> kind==RunicAssembly.SHIELD||kind==RunicAssembly.HELMET||kind==RunicAssembly.CHESTPLATE||kind==RunicAssembly.LEGGINGS||kind==RunicAssembly.BOOTS;
            default -> true;
        };
    }
    public static RunicRune byId(String id){for(var rune:values())if(rune.id.equals(id))return rune;return null;}
}
