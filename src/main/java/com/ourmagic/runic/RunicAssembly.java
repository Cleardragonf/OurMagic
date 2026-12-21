package com.ourmagic.runic;
import java.util.*;
import com.ourmagic.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
public enum RunicAssembly {
    BLADE("body:BLADE_BODY","left_edge:CUTTING_EDGE","right_edge:CUTTING_EDGE?","channel:RUNIC_CHANNEL?"),
    HILT("guard:CROSSGUARD?","core:HANDLE_CORE","pommel:POMMEL?","grip:SOFT?"),
    SWORD("blade:@BLADE","hilt:@HILT","focus:RUNIC_FOCUS?"),
    SHIELD("body:SHIELD_BODY","face:SHIELD_FACEPLATE?","rim:SHIELD_RIM?","boss:SHIELD_BOSS?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?","grip:SOFT?","binding:SOFT?"),
    PICKAXE("head:PICKAXE_HEAD_BODY","left_tip:MINING_TIP","right_tip:MINING_TIP?","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    HELMET("shell:HELMET_SHELL","visor:VISOR?","neck:NECK_GUARD?","fastener:ARMOR_FASTENER?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?","lining:SOFT?","padding:SOFT?","strap:SOFT?"),
    CHESTPLATE("front:CHEST_FRONT_PLATE","back:CHEST_BACK_PLATE","left_shoulder:PAULDRON?","right_shoulder:PAULDRON?","left_arm:ARM_PLATE?","right_arm:ARM_PLATE?","left_elbow:ELBOW_JOINT?","right_elbow:ELBOW_JOINT?","reinforcement:ARMOR_REINFORCEMENT?","fastener:ARMOR_FASTENER?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?","lining:SOFT?","padding:SOFT?","strap:SOFT?"),
    LEGGINGS("waist:WAIST_PLATE","left_thigh:THIGH_PLATE","right_thigh:THIGH_PLATE","left_knee:KNEE_JOINT?","right_knee:KNEE_JOINT?","left_shin:SHIN_PLATE?","right_shin:SHIN_PLATE?","fastener:ARMOR_FASTENER?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?","lining:SOFT?","padding:SOFT?","strap:SOFT?"),
    BOOTS("left_shell:BOOT_SHELL","right_shell:BOOT_SHELL","left_toe:TOE_CAP?","right_toe:TOE_CAP?","left_heel:HEEL_PLATE?","right_heel:HEEL_PLATE?","left_ankle:ANKLE_JOINT?","right_ankle:ANKLE_JOINT?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?","lining:SOFT?","padding:SOFT?","strap:SOFT?"),
    AXE("head:AXE_BODY","edge:AXE_EDGE","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    SHOVEL("head:SHOVEL_BODY","edge:SHOVEL_EDGE","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    HOE("head:HOE_BODY","edge:HOE_EDGE","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    DAGGER("body:DAGGER_BODY","left_edge:DAGGER_EDGE","right_edge:DAGGER_EDGE?","guard:CROSSGUARD?","core:HANDLE_CORE","pommel:POMMEL?","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    GREATSWORD("body:GREATSWORD_BODY","left_edge:GREATSWORD_EDGE","right_edge:GREATSWORD_EDGE?","guard:CROSSGUARD?","core:HANDLE_CORE","pommel:POMMEL?","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    WARHAMMER("head:HAMMER_BODY","left_face:HAMMER_FACE","right_face:HAMMER_FACE?","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    SPEAR("head:SPEAR_BODY","point:SPEAR_POINT","binding:TOOL_BINDING?","shaft:TOOL_SHAFT","focus:RUNIC_FOCUS?","channel:RUNIC_CHANNEL?","grip:SOFT?"),
    BOW("upper_limb:WOOD","lower_limb:WOOD","upper_reinforcement:BOW_REINFORCEMENT?","lower_reinforcement:BOW_REINFORCEMENT?","riser:BOW_RISER?","upper_nock:BOW_NOCK?","lower_nock:BOW_NOCK?","string:STRING","grip:SOFT?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?"),
    ARROW("head:ARROWHEAD","shaft:WOOD","fletching:FEATHER","nock:ARROW_NOCK?","channel:RUNIC_CHANNEL?","focus:RUNIC_FOCUS?");
    public boolean weapon(){return this==SWORD||this==AXE||this==DAGGER||this==GREATSWORD||this==WARHAMMER||this==SPEAR;}
    public boolean tool(){return this==PICKAXE||this==AXE||this==SHOVEL||this==HOE;}
    public boolean defense(){return this==SHIELD||this==HELMET||this==CHESTPLATE||this==LEGGINGS||this==BOOTS;}
    public final String id;
    public final List<Slot> slots;
    RunicAssembly(String... definitions){
        id=name().toLowerCase(Locale.ROOT);
        slots=Arrays.stream(definitions).map(s->s.split(":")).map(s->new Slot(s[0],s[1].replace("?",""),s[1].endsWith("?"))).toList();
    }
    public record Slot(String name,String type,boolean optional){
        public boolean soft(){return type.equals("SOFT")||type.equals("OPTIONAL_SOFT")||type.equals("LEATHER");}
        public boolean organic(){return type.equals("WOOD")||type.equals("FEATHER")||type.equals("STRING");}
        public boolean accepts(ItemStack stack){
            if(stack.isEmpty())return false;
            if(soft())return RunicSoftMaterial.read(stack)!=null;
            if(organic())return RunicRangedMaterials.accepts(type,stack);
            if(type.equals("ARROWHEAD"))return stack.is(ModItems.RUNIC_COMPONENT.get())&&stack.hasTag()&&RunicRangedMaterials.isHead(RunicPart.read(stack.getTag().getString("Part")))&&MoltenMetals.byId(stack.getTag().getString("Material"))!=null;
            if(type.startsWith("@")){
                var assembly=RunicAssembly.valueOf(type.substring(1));
                return stack.is(ModItems.RUNIC_EQUIPMENT.get(assembly).get())&&assembly.valid(stack);
            }
            return stack.is(ModItems.RUNIC_COMPONENT.get())&&stack.hasTag()
                &&RunicPart.valueOf(type).id.equals(stack.getTag().getString("Part"))
                &&MoltenMetals.byId(stack.getTag().getString("Material"))!=null;
        }
    }
    public boolean valid(ItemStack stack){
        if(!stack.hasTag())return false;
        var data=stack.getTag().getCompound("Components");
        for(var slot:slots)if(!slot.accepts(ItemStack.of(data.getCompound(slot.name)))&&!(slot.optional()&&!data.contains(slot.name)))return false;
        return true;
    }
    public ItemStack assemble(Map<String,ItemStack> parts){
        for(var slot:slots)if(!slot.accepts(parts.getOrDefault(slot.name,ItemStack.EMPTY))&&!(slot.optional()&&!parts.containsKey(slot.name)))return ItemStack.EMPTY;
        ItemStack result=new ItemStack(ModItems.RUNIC_EQUIPMENT.get(this).get());
        CompoundTag data=new CompoundTag();
        for(var slot:slots){if(!parts.containsKey(slot.name))continue;var piece=parts.get(slot.name).copy();piece.setCount(1);data.put(slot.name,piece.save(new CompoundTag()));}
        result.getOrCreateTag().put("Components",data);
        if(this==ARROW)result.setCount(slots.stream().filter(s->parts.containsKey(s.name())).mapToInt(s->parts.get(s.name()).getCount()).min().orElse(1));
        return result;
    }
    public List<Piece> pieces(ItemStack stack){
        List<Piece> result=new ArrayList<>();collect(stack,"",result);return result;
    }
    private void collect(ItemStack stack,String prefix,List<Piece> result){
        if(!valid(stack))return;
        var data=stack.getTag().getCompound("Components");
        for(var slot:slots){
            var piece=ItemStack.of(data.getCompound(slot.name));
            if(piece.isEmpty())continue;
            if(slot.type.startsWith("@"))valueOf(slot.type.substring(1)).collect(piece,prefix+slot.name+".",result);
            else if(!slot.soft()&&!slot.organic())result.add(new Piece(prefix+slot.name,RunicPart.read(piece.getTag().getString("Part")),MoltenMetals.byId(piece.getTag().getString("Material"))));
        }
    }
    public java.util.Map<String,RunicSoftMaterial> softParts(ItemStack stack){
        var result=new java.util.LinkedHashMap<String,RunicSoftMaterial>();if(!valid(stack))return result;
        var data=stack.getTag().getCompound("Components");for(var slot:slots){var piece=ItemStack.of(data.getCompound(slot.name));if(slot.soft()){var m=RunicSoftMaterial.read(piece);if(m!=null)result.put(slot.name,m);}else if(slot.type.startsWith("@"))valueOf(slot.type.substring(1)).softParts(piece).forEach((k,v)->result.put(slot.name+"."+k,v));}return result;
    }
    public record Piece(String slot,RunicPart part,MoltenMetals metal){}
}
