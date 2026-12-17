package com.ourmagic.runic;
import net.minecraft.world.item.ItemStack;
public record RunicEquipmentStats(int durability,double attack,double speed,int armor,double toughness,int capacity,double conductivity,int miningLevel){
    public static RunicEquipmentStats of(RunicAssembly kind,ItemStack stack){
        var pieces=kind.pieces(stack);
        if(pieces.isEmpty())return new RunicEquipmentStats(1,0,0,0,0,0,0,0);
        double durability=0,weight=0,protection=0,sharpness=0,conductivity=0,capacity=0,hardness=0;
        int edges=0,plates=0,magic=0;
        for(var p:pieces){
            var s=RunicMaterialStats.of(p.metal());
            durability+=s.durability();weight+=s.weight();
            switch(p.part()){
                case CUTTING_EDGE,MINING_TIP -> {sharpness+=s.sharpness();hardness+=s.hardness();edges++;}
                case HELMET_SHELL,VISOR,NECK_GUARD,CHEST_FRONT_PLATE,CHEST_BACK_PLATE,PAULDRON,ARM_PLATE,WAIST_PLATE,THIGH_PLATE,SHIN_PLATE,BOOT_SHELL,TOE_CAP,HEEL_PLATE,ARMOR_REINFORCEMENT,SHIELD_BODY,SHIELD_FACEPLATE -> {protection+=s.protection();plates++;}
                case RUNIC_CHANNEL,RUNIC_FOCUS -> {conductivity+=s.conductivity();capacity+=s.capacity()*(p.part()==RunicPart.RUNIC_FOCUS?6:3);magic++;}
                default -> {}
            }
        }
        double avgWeight=weight/pieces.size(),p=protection/Math.max(1,plates);
        double armorScale=switch(kind){case HELMET,BOOTS->.45;case CHESTPLATE->1.0;case LEGGINGS->.75;default->0;};
        return new RunicEquipmentStats(Math.max(1,(int)(durability/pieces.size()*2)),2+sharpness/Math.max(1,edges)*.7,
            Math.max(.5,2.5-avgWeight*.14),(int)Math.round(p*armorScale),Math.max(0,(p-5)*armorScale),
            (int)capacity,conductivity/Math.max(1,magic),Math.min(3,(int)(hardness/Math.max(1,edges)/2)));
    }
}
