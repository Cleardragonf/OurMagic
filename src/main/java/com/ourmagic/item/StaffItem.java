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

    public static float castProgress(ItemStack stack, long tick, float partialTick) {
        if (!(stack.getItem() instanceof StaffItem) || !stack.hasTag()
                || !stack.getTag().contains("OurMagicStaffCastTick")) return -1F;
        float elapsed = tick - stack.getTag().getLong("OurMagicStaffCastTick") + partialTick;
        return elapsed >= 0F && elapsed < 16F ? elapsed / 16F : -1F;
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack pose,
                    net.minecraft.client.player.LocalPlayer player, net.minecraft.world.entity.HumanoidArm arm,
                    ItemStack stack, float partialTick, float equipProgress, float swingProgress) {
                float side = arm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1F : -1F;
                float cast = castProgress(stack, player.level().getGameTime(), partialTick);
                if (cast >= 0F) {
                    float blend = Math.min(1F, Math.min(cast * 6F, (1F-cast)*5F));
                    float circle = cast * (float)Math.PI * 4F;
                    pose.translate(side * 0.56F * (1F-blend) + Math.cos(circle)*0.055F*blend,
                            -0.52F + 0.12F*blend + Math.sin(circle)*0.055F*blend, -0.72F-0.22F*blend);
                    pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float)Math.cos(circle)*8F*blend));
                    pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)Math.sin(circle)*8F*blend));
                    return true;
                }
                float speed = Math.min(1F, (float)player.getDeltaMovement().horizontalDistance() * 5F);
                float phase = (player.tickCount + partialTick) * 0.55F;
                float swing = (float)Math.sin(Math.PI * swingProgress);
                float sweep = (float)Math.sin(Math.PI * Math.sqrt(swingProgress));
                pose.translate(side * (0.56F - swing * 0.50F),
                        -0.52F - equipProgress * 0.6F + Math.sin(phase) * speed * 0.035F,
                        -0.72F - swing * 0.15F);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * (75F * sweep - 35F * swing)));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * (3F + (float)Math.cos(phase)*speed*4F - 95F*swing)));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-8F + (float)Math.sin(phase)*speed*5F - 15F*swing));
                return true;
            }
        });
    }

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
        appendModifierDetails(data, tooltip);
        tooltip.add(Component.literal("Melee: "+String.format(java.util.Locale.ROOT,"%.1f",data.meleeDamage())+" damage").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Active: "+data.activeSpellName()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Spells: "+data.spells().size()+" | Cost: "+data.activeManaCost()+" mana").withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.literal("Sneak + right click cycles spells").withStyle(ChatFormatting.DARK_GRAY));
    }
}
