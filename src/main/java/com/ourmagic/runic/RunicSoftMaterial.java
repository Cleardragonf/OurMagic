package com.ourmagic.runic;
import com.ourmagic.registry.ModItems;
import net.minecraft.world.item.*;
import java.util.Locale;
public enum RunicSoftMaterial {
    COWHIDE("physical",5,3),
    POLAR_BEAR_FUR("frost",20,5),
    RABBIT_FUR("frost",10,1),
    WOLF_HIDE("physical",8,2),
    GOAT_HIDE("earth",12,3),
    SPIDER_SILK("wind",12,1),
    HOGLIN_HIDE("fire",18,4),
    STRIDER_HIDE("fire",25,3),
    PHANTOM_MEMBRANE("dark",15,2),
    FROSTWEAVE("frost",30,3),
    EMBERWEAVE("fire",30,3),
    STORMSILK("storm",25,1),
    VOIDCLOTH("dark",25,2),
    ARCANESILK("arcane",25,1),
    LIFEWOVEN("life",25,2),
    STONEHIDE("earth",25,3),
    TIDEWEAVE("water",25,2),
    ENDERHIDE("dimensional",25,2);
    public final String id,element;
    public final int resistance,weight;
    RunicSoftMaterial(String e,int r,int w){id=name().toLowerCase(Locale.ROOT);element=e;resistance=r;weight=w;}
    public static RunicSoftMaterial read(ItemStack stack){
        if(stack.is(Items.LEATHER))return COWHIDE; // legacy compatibility
        if(!stack.is(ModItems.RUNIC_FABRIC.get())||!stack.hasTag())return null;
        String id=stack.getTag().getString("SoftMaterial");
        for(var m:values())if(m.id.equals(id))return m;
        return null;
    }
    public ItemStack create(){
        var s=new ItemStack(ModItems.RUNIC_FABRIC.get());s.getOrCreateTag().putString("SoftMaterial",id);return s;
    }
    public static RunicSoftMaterial raw(ItemStack s){
        if(s.is(Items.LEATHER))return COWHIDE;
        if(s.is(ModItems.RAW_HIDES.get("polar_bear_fur").get()))return POLAR_BEAR_FUR;
        if(s.is(Items.RABBIT_HIDE))return RABBIT_FUR;
        if(s.is(ModItems.RAW_HIDES.get("wolf_hide").get()))return WOLF_HIDE;
        if(s.is(ModItems.RAW_HIDES.get("goat_hide").get()))return GOAT_HIDE;
        if(s.is(Items.STRING))return SPIDER_SILK;
        if(s.is(ModItems.RAW_HIDES.get("hoglin_hide").get()))return HOGLIN_HIDE;
        if(s.is(ModItems.RAW_HIDES.get("strider_hide").get()))return STRIDER_HIDE;
        if(s.is(Items.PHANTOM_MEMBRANE))return PHANTOM_MEMBRANE;
        return null;
    }
}
