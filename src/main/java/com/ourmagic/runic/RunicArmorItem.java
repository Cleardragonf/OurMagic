package com.ourmagic.runic;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class RunicArmorItem extends ArmorItem {
    private final RunicAssembly kind;
    public RunicArmorItem(RunicAssembly kind,Type type,Properties p){super(ArmorMaterials.IRON,type,p);this.kind=kind;}
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(
                    net.minecraft.world.entity.LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                    net.minecraft.client.model.HumanoidModel<?> original) {
                if (!kind.valid(stack)) return original;
                return com.ourmagic.client.RunicWornArmorModel.forStack(kind, stack, original);
            }
        });
    }
    @Override public String getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity,
            EquipmentSlot slot, String type) {
        return kind.valid(stack) ? "ourmagic:textures/models/armor/runic_material_atlas.png"
            : "minecraft:textures/models/armor/iron_layer_" + (slot == EquipmentSlot.LEGS ? "2" : "1") + ".png";
    }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack,net.minecraft.world.item.enchantment.Enchantment enchantment){
        return enchantment!=net.minecraft.world.item.enchantment.Enchantments.MENDING&&super.canApplyAtEnchantingTable(stack,enchantment);
    }
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack ingredient){return false;}
    @Override public boolean isRepairable(ItemStack stack){return false;}
    @Override public int getMaxDamage(ItemStack stack){return RunicEquipmentStats.of(kind,stack).durability();}
    @Override public Multimap<Attribute,AttributeModifier> getAttributeModifiers(EquipmentSlot slot,ItemStack stack){
        if(slot!=getEquipmentSlot()||!kind.valid(stack))return ImmutableMultimap.of();
        var s=RunicEquipmentStats.of(kind,stack);
        UUID id=UUID.nameUUIDFromBytes(("ourmagic:"+slot.getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return ImmutableMultimap.<Attribute,AttributeModifier>builder()
            .put(Attributes.ARMOR,new AttributeModifier(id,"Runic armor",s.armor(),AttributeModifier.Operation.ADDITION))
            .put(Attributes.ARMOR_TOUGHNESS,new AttributeModifier(id,"Runic toughness",s.toughness(),AttributeModifier.Operation.ADDITION)).build();
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){RunicEquipmentItem.tooltip(kind,stack,lines);}
}
