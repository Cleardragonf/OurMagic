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

    public static float meleeProgress(ItemStack stack, long tick, float partialTick) {
        if (!stack.hasTag() || !stack.getTag().contains("OurMagicStaffMeleeTick")) return -1F;
        float elapsed = tick - stack.getTag().getLong("OurMagicStaffMeleeTick") + partialTick;
        return elapsed >= 0F && elapsed < 6F ? elapsed / 6F : -1F;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, net.minecraft.world.entity.Entity entity) {
        // The normal attack packet must not also damage the crosshair target.
        if (!player.level().isClientSide) sweep(player, stack);
        return true;
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        // Vanilla sends a swing packet even for a miss, allowing frontal attacks without a selected mob.
        if (entity instanceof Player player && player.getMainHandItem() == stack) {
            if (!player.level().isClientSide) sweep(player, stack);
        }
        return false;
    }

    private static void sweep(Player player, ItemStack stack) {
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (player.getMainHandItem() != stack || player.isSpectator()) return;
        long now = level.getGameTime();
        if (stack.hasTag() && stack.getTag().contains("OurMagicStaffMeleeTick")
                && now - stack.getTag().getLong("OurMagicStaffMeleeTick") < 20L) return;
        if (player.getAttackStrengthScale(0.5F) < 0.9F) return;
        WandTemplates.ensureInitialized(stack);
        WandData data = WandData.read(stack);
        stack.getOrCreateTag().putLong("OurMagicStaffMeleeTick", now);
        player.resetAttackStrengthTicker();
        var forward = net.minecraft.world.phys.Vec3.directionFromRotation(0F, player.getYRot());
        final double reach = 3.5;
        boolean hit = false;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(reach, 1.0, reach),
                e -> e != player && e.isAlive() && e.isAttackable() && !e.isSpectator()
                        && !player.isAlliedTo(e) && !e.isAlliedTo(player))) {
            if (target instanceof Player other && !player.canHarmPlayer(other)) continue;
            var delta = target.position().subtract(player.position());
            double horizontal = delta.horizontalDistance();
            if (horizontal > reach || Math.abs(delta.y) > 1.5 || !player.hasLineOfSight(target)) continue;
            if (horizontal > 0.001 && (delta.x*forward.x + delta.z*forward.z)/horizontal < Math.cos(Math.toRadians(65))) continue;
            if (target.hurt(player.damageSources().playerAttack(player), (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                target.knockback(0.35, -delta.x, -delta.z);
                hit = true;
            }
        }
        if (hit) {
            int gained = data.addWandXp(Math.max(1, Math.round(5*data.xpMultiplier())));
            data.save(stack);
            if (gained > 0) player.displayClientMessage(Component.literal("Your staff reached level "+data.wandLevel()).withStyle(ChatFormatting.GOLD), true);
        }
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK,
                player.getX()+forward.x*1.3, player.getY()+1.0, player.getZ()+forward.z*1.3, 1, 0,0,0,0);
        player.getInventory().setChanged();
    }

    private static boolean outwardCast(ItemStack stack) {
        String shape = stack.getOrCreateTag().getString("OurMagicStaffCastShape");
        return switch (shape) {
            case "target", "point", "block", "target_aoe", "ally_target_aoe" -> true;
            default -> false;
        };
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private final net.minecraft.client.model.HumanoidModel.ArmPose ritual =
                    net.minecraft.client.model.HumanoidModel.ArmPose.create("OURMAGIC_STAFF_RITUAL", true, (model, entity, arm) -> {
                        ItemStack staff = entity.getMainHandItem().getItem() instanceof StaffItem ? entity.getMainHandItem() : entity.getOffhandItem();
                        float p = castProgress(staff, entity.level().getGameTime(), 0F);
                        float blend = Math.max(0F, Math.min(1F, Math.min(p*6F,(1F-p)*5F)));
                        float orbit = p * (float)Math.PI * 4F;
                        if (outwardCast(staff)) {
                            model.rightArm.xRot = model.head.xRot - 1.55F;
                            model.leftArm.xRot = model.rightArm.xRot + 0.12F;
                            model.rightArm.yRot = model.head.yRot - 0.18F;
                            model.leftArm.yRot = model.head.yRot + 0.32F;
                            model.rightArm.zRot = 0F;
                            model.leftArm.zRot = 0F;
                            return;
                        }
                        model.rightArm.xRot = -1.35F + (float)Math.sin(orbit)*0.10F*blend;
                        model.leftArm.xRot = model.rightArm.xRot;
                        model.rightArm.yRot = -0.30F + (float)Math.cos(orbit)*0.08F*blend;
                        model.leftArm.yRot = 0.30F + (float)Math.cos(orbit)*0.08F*blend;
                        model.rightArm.zRot = 0F;
                        model.leftArm.zRot = 0F;
                    });

            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(LivingEntity entity,
                    net.minecraft.world.InteractionHand hand, ItemStack stack) {
                if (castProgress(stack, entity.level().getGameTime(), 0F) >= 0F
                        && entity.getItemInHand(hand == net.minecraft.world.InteractionHand.MAIN_HAND
                        ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND).isEmpty()) {
                    return ritual;
                }
                return null;
            }

            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack pose,
                    net.minecraft.client.player.LocalPlayer player, net.minecraft.world.entity.HumanoidArm arm,
                    ItemStack stack, float partialTick, float equipProgress, float swingProgress) {
                float side = arm == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1F : -1F;
                float cast = castProgress(stack, player.level().getGameTime(), partialTick);
                if (cast >= 0F) {
                    float blend = Math.min(1F, Math.min(cast * 6F, (1F-cast)*5F));
                    if (outwardCast(stack)) {
                        // Model's crystal points along +Y. Rotate toward camera-forward (-Z).
                        float thrust = (float)Math.sin(Math.PI * cast);
                        pose.translate(side * (0.56F - 0.32F * blend), -0.52F + 0.30F * blend,
                                -0.72F - 0.23F * thrust);
                        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90F * blend));
                        return true;
                    }
                    float circle = cast * (float)Math.PI * 4F;
                    pose.translate(side * 0.56F * (1F-blend) + Math.cos(circle)*0.055F*blend,
                            -0.52F + 0.12F*blend + Math.sin(circle)*0.055F*blend, -0.72F-0.22F*blend);
                    pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float)Math.cos(circle)*8F*blend));
                    pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)Math.sin(circle)*8F*blend));
                    return true;
                }
                float speed = Math.min(1F, (float)player.getDeltaMovement().horizontalDistance() * 5F);
                float phase = (player.tickCount + partialTick) * 0.55F;
                float melee = meleeProgress(stack, player.level().getGameTime(), partialTick);
                if (melee >= 0F) {
                    float blend = Math.min(1F, Math.min(melee * 8F, (1F-melee)*4F));
                    float arc = 65F - 130F * Math.max(0F, Math.min(1F, (melee-0.10F)/0.50F));
                    pose.translate(side * (0.56F*(1F-blend) + 0.30F*blend*(arc/65F)),
                            -0.52F + 0.16F*blend, -0.72F-0.12F*blend);
                    pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-side*arc*blend));
                    pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-75F*blend));
                    return true;
                }
                pose.translate(side * 0.56F, -0.52F - equipProgress * 0.6F + Math.sin(phase)*speed*0.035F, -0.72F);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side*(3F+(float)Math.cos(phase)*speed*4F)));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-8F+(float)Math.sin(phase)*speed*5F));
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
                        -3.0,AttributeModifier.Operation.ADDITION));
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
        tooltip.add(Component.literal("Requires empty offhand to cast; realm gateway address paper is the only exception.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Sneak + right click cycles spells").withStyle(ChatFormatting.DARK_GRAY));
    }
}
