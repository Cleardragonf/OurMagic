package com.ourmagic.item;

import com.ourmagic.wand.WandData;
import com.ourmagic.wand.WandTemplates;
import com.ourmagic.wand.WandModifier;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/** A melee-capable casting tool using the same authoritative spell pipeline as wands. */
public final class StaffItem extends WandItem {
    public StaffItem(Properties properties) { super(properties); }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if(slot != EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot,stack);
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,"Staff damage",
                        WandData.read(stack).meleeDamage()-1.0,AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_UUID,"Staff speed",
                        -2.8,AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if(!attacker.level().isClientSide && attacker instanceof Player player) {
            WandTemplates.ensureInitialized(stack);
            WandData data=WandData.read(stack);
            int gained=data.addWandXp(Math.max(1,Math.round(5*data.xpMultiplier())));
            data.save(stack);
            player.getInventory().setChanged();
            if(gained>0) player.displayClientMessage(Component.literal("Your staff reached level "+data.wandLevel()).withStyle(ChatFormatting.GOLD),true);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        WandData data=WandData.read(stack);
        tooltip.add(Component.literal("Staff Level: "+data.wandLevel()+"/20  XP "+data.wandXp()+"/"+data.wandXpToNextLevel()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Modifiers: "+data.usedWandModifierSlots()+"/"+data.wandModifierSlots()).withStyle(ChatFormatting.GRAY));
        data.modifiers().forEach((key,rank)->tooltip.add(Component.literal("  "+WandModifier.byKey(key).map(WandModifier::displayName).orElse(key)+" "+rank).withStyle(ChatFormatting.DARK_AQUA)));
        tooltip.add(Component.literal("Melee: "+String.format(java.util.Locale.ROOT,"%.1f",data.meleeDamage())+" damage").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Active: "+data.activeSpellName()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Spells: "+data.spells().size()+" | Cost: "+data.activeManaCost()+" mana").withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.literal("Sneak + right click cycles spells").withStyle(ChatFormatting.DARK_GRAY));
    }
}
