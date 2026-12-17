package com.ourmagic.network;

import com.ourmagic.advancement.ModCriteriaTriggers;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellIngredients;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.item.GrimoireItem;
import com.ourmagic.registry.ModItems;
import com.ourmagic.wand.WandData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CraftSpellPacket(InteractionHand hand, String spellKey, Target target) {
    public static final String TAG_SPELL_KEY = "OurMagicSpell";

    public static void encode(CraftSpellPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.hand);
        buffer.writeUtf(packet.spellKey, 256);
        buffer.writeEnum(packet.target);
    }

    public static CraftSpellPacket decode(FriendlyByteBuf buffer) {
        return new CraftSpellPacket(buffer.readEnum(InteractionHand.class), buffer.readUtf(256), buffer.readEnum(Target.class));
    }

    public static void handle(CraftSpellPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() == null) {
                return;
            }

            Spell spell = SpellRegistry.get(packet.spellKey);
            if (spell == null) {
                context.getSender().displayClientMessage(Component.literal("Unknown spell: " + packet.spellKey).withStyle(ChatFormatting.RED), false);
                return;
            }

            ItemStack wand = context.getSender().getItemInHand(packet.hand);
            if (!wand.is(ModItems.WAND.get()) && !wand.is(ModItems.ADMIN_WAND.get()) && !wand.is(ModItems.STAFF.get())) {
                return;
            }

            WandData data = WandData.read(wand);
            CraftCheck craftCheck = canCraftRecipe(packet.spellKey);
            if (!craftCheck.allowed()) {
                context.getSender().displayClientMessage(Component.literal("Unsupported spell effect and shape recipe.").withStyle(ChatFormatting.RED), false);
                return;
            }
            if (spell instanceof com.ourmagic.magic.creation.CreationSpell creation && !creation.canCraft(context.getSender())) {
                context.getSender().displayClientMessage(Component.literal("Creation parameters exceed your unlocked casting limits."), false);
                return;
            }
            boolean hasIngredients = SpellIngredients.has(context.getSender().getInventory(), packet.spellKey);
            if (!hasIngredients) {
                context.getSender().displayClientMessage(Component.literal("Missing spellcraft ingredients.").withStyle(ChatFormatting.RED), false);
                return;
            }

            SpellInstance craftedSpell = SpellInstance.roll(packet.spellKey, context.getSender().getRandom());
            boolean wardRecipe = isWardRecipe(packet.spellKey);
            if (wardRecipe) {
                context.getSender().displayClientMessage(Component.literal("Ward recipes are prepared as Ward Diagrams in the Ward Crafter.").withStyle(ChatFormatting.RED), false);
                return;
            }

            if (packet.target == Target.WAND) {
                if (data.addSpell(craftedSpell)) {
                    consumeSpellcraftCost(context.getSender().getInventory(), packet.spellKey, hasIngredients);
                    com.ourmagic.magic.GrimoireKnowledge.recordSpell(com.ourmagic.magic.GrimoireKnowledge.researchBook(context.getSender()), packet.spellKey);
                    context.getSender().getInventory().setChanged();
                    data.save(wand);
                    context.getSender().getInventory().setChanged();
                    ModCriteriaTriggers.awardSpell(context.getSender(), craftedSpell.key());
                    context.getSender().displayClientMessage(Component.literal("Added " + craftedSpell.displayName() + " to wand").withStyle(ChatFormatting.AQUA), false);
                } else {
                    context.getSender().displayClientMessage(Component.literal("That wand already knows " + craftedSpell.displayName()).withStyle(ChatFormatting.YELLOW), false);
                }
                return;
            }

            if (packet.target == Target.GRIMOIRE) {
                InteractionHand grimoireHand = packet.hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                ItemStack grimoire = context.getSender().getItemInHand(grimoireHand);
                if (!grimoire.is(ModItems.GRIMOIRE.get())) {
                    context.getSender().displayClientMessage(Component.literal("Hold a grimoire in your other hand.").withStyle(ChatFormatting.RED), false);
                    return;
                }
                if (GrimoireItem.addSpell(grimoire, craftedSpell)) {
                    consumeSpellcraftCost(context.getSender().getInventory(), packet.spellKey, hasIngredients);
                    com.ourmagic.magic.GrimoireKnowledge.recordSpell(com.ourmagic.magic.GrimoireKnowledge.researchBook(context.getSender()), packet.spellKey);
                    context.getSender().getInventory().setChanged();
                    context.getSender().getInventory().setChanged();
                    ModCriteriaTriggers.awardSpell(context.getSender(), craftedSpell.key());
                    context.getSender().displayClientMessage(Component.literal("Added " + craftedSpell.displayName() + " to grimoire").withStyle(ChatFormatting.AQUA), false);
                } else {
                    context.getSender().displayClientMessage(Component.literal("That exact spell roll is already stored: " + craftedSpell.displayName()).withStyle(ChatFormatting.YELLOW), false);
                }
                return;
            }

            consumeSpellcraftCost(context.getSender().getInventory(), packet.spellKey, hasIngredients);
                    com.ourmagic.magic.GrimoireKnowledge.recordSpell(com.ourmagic.magic.GrimoireKnowledge.researchBook(context.getSender()), packet.spellKey);
                    context.getSender().getInventory().setChanged();
            ItemStack paper = new ItemStack(Items.PAPER);
            craftedSpell.writeToItem(paper);
            ModCriteriaTriggers.awardSpell(context.getSender(), craftedSpell.key());
            if (!context.getSender().getInventory().add(paper)) {
                context.getSender().drop(paper, false);
            }
        });
        context.setPacketHandled(true);
    }

    public enum Target {
        WAND,
        PAPER,
        GRIMOIRE
    }

    private static CraftCheck canCraftRecipe(String spellKey) {
        java.util.List<String> requestedPayloads = SpellRegistry.payloadParts(spellKey);
        if (requestedPayloads.isEmpty()) {
            return new CraftCheck(false, 0);
        }

        return new CraftCheck(SpellRegistry.isValidRecipe(spellKey), requestedPayloads.size());
    }

    private static void consumeSpellcraftCost(net.minecraft.world.Container inventory, String spellKey, boolean hasIngredients) {
        if (hasIngredients) {
            SpellIngredients.consume(inventory, spellKey);
        }
    }

    private static boolean isWardRecipe(String spellKey) {
        return SpellRegistry.isWardRecipe(spellKey);
    }

    private record CraftCheck(boolean allowed, int effectCount) {
    }
}
