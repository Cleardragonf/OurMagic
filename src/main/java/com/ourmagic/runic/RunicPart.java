package com.ourmagic.runic;

import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import com.ourmagic.registry.ModItems;

public enum RunicPart {
    BLADE_BODY(432),
    CUTTING_EDGE(144),
    RUNIC_CHANNEL(72),
    CROSSGUARD(144),
    RUNIC_FOCUS(144),
    HANDLE_CORE(144),
    POMMEL(72),
    SHIELD_BODY(576),
    SHIELD_FACEPLATE(432),
    SHIELD_RIM(288),
    SHIELD_BOSS(144),
    PICKAXE_HEAD_BODY(288),
    MINING_TIP(144),
    TOOL_BINDING(72),
    TOOL_SHAFT(144),
    HELMET_SHELL(432),
    VISOR(144),
    NECK_GUARD(144),
    CHEST_FRONT_PLATE(576),
    CHEST_BACK_PLATE(576),
    PAULDRON(288),
    ARM_PLATE(144),
    ELBOW_JOINT(72),
    WAIST_PLATE(288),
    THIGH_PLATE(288),
    KNEE_JOINT(72),
    SHIN_PLATE(288),
    BOOT_SHELL(288),
    TOE_CAP(144),
    HEEL_PLATE(144),
    ANKLE_JOINT(72),
    ARMOR_REINFORCEMENT(144),
    ARMOR_FASTENER(72),
    AXE_BODY(288),
    AXE_EDGE(144),
    SHOVEL_BODY(288),
    SHOVEL_EDGE(144),
    HOE_BODY(144),
    HOE_EDGE(72),
    DAGGER_BODY(144),
    DAGGER_EDGE(72),
    GREATSWORD_BODY(576),
    GREATSWORD_EDGE(288),
    HAMMER_BODY(576),
    HAMMER_FACE(144),
    SPEAR_BODY(288),
    SPEAR_POINT(144),
    BOW_REINFORCEMENT(72),
    BOW_RISER(144),
    BOW_NOCK(36),
    ARROW_NOCK(18),
    BROADHEAD(36),
    BODKIN(36),
    BLUNT(36),
    BARBED(36),
    CRESCENT(36),
    RUNIC_ARROWHEAD(36);
    public final int amount;
    public final String id;
    RunicPart(int amount){this.amount=amount;this.id=name().toLowerCase(Locale.ROOT);}
    public ItemStack create(MoltenMetals metal){
        ItemStack stack=new ItemStack(ModItems.RUNIC_COMPONENT.get());
        stack.getOrCreateTag().putString("Part",id);
        stack.getOrCreateTag().putString("Material",metal.id);
        return stack;
    }
    public static RunicPart read(String id){
        for(var part:values())if(part.id.equals(id))return part;
        return null;
    }
}
