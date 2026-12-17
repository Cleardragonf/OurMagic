package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.tags.ItemTags;
public final class RunicRangedMaterials {
    private RunicRangedMaterials(){}
    public static boolean isHead(RunicPart p){return p!=null&&switch(p){case BROADHEAD,BODKIN,BLUNT,BARBED,CRESCENT,RUNIC_ARROWHEAD->true;default->false;};}
    public static boolean accepts(String type,ItemStack stack){
        return switch(type){
            case "WOOD" -> stack.is(ItemTags.PLANKS)||stack.is(Items.BAMBOO)||stack.is(Items.STICK);
            case "FEATHER" -> stack.is(Items.FEATHER)||stack.is(Items.PHANTOM_MEMBRANE);
            case "STRING" -> stack.is(Items.STRING)||java.util.Set.of(RunicSoftMaterial.SPIDER_SILK,RunicSoftMaterial.STORMSILK,RunicSoftMaterial.ARCANESILK).contains(java.util.Optional.ofNullable(RunicSoftMaterial.read(stack)).orElse(RunicSoftMaterial.COWHIDE));
            default -> false;
        };
    }
}
