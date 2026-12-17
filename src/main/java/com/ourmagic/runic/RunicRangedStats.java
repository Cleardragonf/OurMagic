package com.ourmagic.runic;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Mth;

/** Minecraft-only balance coefficients; derived from the fused component data. */
public final class RunicRangedStats {
    private RunicRangedStats(){}
    public record Bow(int drawTicks,float speed,float spread,int durability){}
    public record Arrow(float speed,float spread,float damage,float gravity,RunicPart head){}
    private static ItemStack component(ItemStack stack,String slot){
        return stack.hasTag()?ItemStack.of(stack.getTag().getCompound("Components").getCompound(slot)):ItemStack.EMPTY;
    }
    private static double wood(ItemStack stack){
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        return switch(id==null?"":id.getPath()){
            case "bamboo","bamboo_planks"->.8;
            case "spruce_planks","birch_planks"->.9;
            case "dark_oak_planks","mangrove_planks"->1.2;
            case "crimson_planks","warped_planks"->1.1;
            default->1;
        };
    }
    public static Bow bow(ItemStack stack){
        if(!RunicAssembly.BOW.valid(stack))return new Bow(20,1,1,1);
        double weight=0,stability=0;int count=0;
        for(var piece:RunicAssembly.BOW.pieces(stack)){
            if(!piece.slot().contains("reinforcement")&&!piece.slot().equals("riser"))continue;
            var s=RunicMaterialStats.of(piece.metal());weight+=s.weight();stability+=s.stability();count++;
        }
        weight/=Math.max(1,count);stability/=Math.max(1,count);
        double upper=wood(component(stack,"upper_limb")),lower=wood(component(stack,"lower_limb")),balance=Math.abs(upper-lower);
        var fiber=RunicSoftMaterial.read(component(stack,"string"));
        double tension=fiber==RunicSoftMaterial.STORMSILK?1.12:fiber==RunicSoftMaterial.ARCANESILK?1.06:1;
        double draw=(18+weight*.65+(upper+lower-2)*4)/tension;
        return new Bow(Mth.clamp((int)Math.round(draw),15,28),(float)Mth.clamp(tension*(.9+stability*.015),.85,1.2),
            (float)Mth.clamp(1.15-stability*.04+balance*.6,.65,1.5),
            Math.max(1,(int)(RunicEquipmentStats.of(RunicAssembly.BOW,stack).durability()*(1-balance*.15)*tension)));
    }
    public static Arrow arrow(ItemStack stack){
        if(!RunicAssembly.ARROW.valid(stack))return new Arrow(1,1,1,.05f,null);
        var head=RunicAssembly.ARROW.pieces(stack).stream().filter(s->s.slot().equals("head")).findFirst().orElseThrow();
        var s=RunicMaterialStats.of(head.metal());
        double mass=wood(component(stack,"shaft"))*.4+s.weight()*.1;
        double spread=component(stack,"fletching").is(Items.PHANTOM_MEMBRANE)?.82:1;
        float damage=switch(head.part()){case BROADHEAD->1.12f;case BODKIN->1.04f;case BLUNT->.65f;case BARBED->.95f;case CRESCENT->1.02f;case RUNIC_ARROWHEAD->.9f;default->1;};
        return new Arrow((float)Mth.clamp(1.12-mass*.12,.85,1.12),(float)Mth.clamp(spread*(1.2-s.stability()*.035),.65,1.3),
            damage*(.85f+s.sharpness()*.025f),(float)Mth.clamp(.05+(mass-1)*.008,.043,.058),head.part());
    }
    public static float power(int elapsed,int drawTicks){
        float f=Math.max(0,elapsed)/(float)Math.max(1,drawTicks);
        return Math.min(1,(f*f+2*f)/3);
    }
}
