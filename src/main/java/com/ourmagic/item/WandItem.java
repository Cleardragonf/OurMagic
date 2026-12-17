package com.ourmagic.item;

import com.ourmagic.advancement.ModCriteriaTriggers;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.PlayerChanting;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.spell.runtime.MagicStatusEffects;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.network.CraftSpellPacket;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.registry.ModItems;
import com.ourmagic.util.PlayerTitles;
import com.ourmagic.wand.WandData;
import com.ourmagic.wand.WandModifier;
import com.ourmagic.wand.WandTemplates;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WandItem extends Item {
    private static final int SPELL_TOOLTIP_WINDOW = 8;
    private final boolean admin;

    public WandItem(Properties properties) {
        this(properties, false);
    }

    public WandItem(Properties properties, boolean admin) {
        super(properties);
        this.admin = admin;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && !stack.getOrCreateTag().contains(WandData.TAG_TEMPLATE)) {
            // Covers raw wands created by vanilla /give or third-party mods. Roll exactly once
            // on the server, persist the result to NBT, then let normal inventory sync send it.
            WandTemplates.ensureInitialized(stack, admin);
            if (entity instanceof Player player) {
                player.getInventory().setChanged();
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Random wand generation is authoritative on the server only. The client must only
        // render/read the NBT it receives, otherwise inventory sync can cause visible rerolls.
        if (!level.isClientSide) {
            WandTemplates.ensureInitialized(stack, admin);
        }
        WandData data = WandData.read(stack);

        if (tryAddSpellSource(level, player, hand, stack, data)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                data.cycleSpell(1);
                data.save(stack);
                player.displayClientMessage(Component.translatable("message.ourmagic.cycled", data.activeSpellName()).withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        Spell spell = SpellRegistry.get(data.activeSpell());
        if (spell == null) {
            player.displayClientMessage(Component.translatable("message.ourmagic.unsupported_spell", data.activeSpell()).withStyle(ChatFormatting.RED), false);
            return InteractionResultHolder.fail(stack);
        }

        if (data.cooldownUntil() > level.getGameTime()) {
            return InteractionResultHolder.fail(stack);
        }

        return castActiveSpell((ServerPlayer) player, stack, 1.0F)
                ? InteractionResultHolder.success(stack)
                : InteractionResultHolder.fail(stack);
    }

    public static boolean castActiveSpell(ServerPlayer player, ItemStack stack, float focusMultiplier) {
        if (stack.getItem() instanceof StaffItem) {
            String key=WandData.read(stack).activeSpell();
            boolean addressException=(key.equals("ritual@point")||key.equals("warp@target")||key.equals("warp@self"))
                    && com.ourmagic.magic.RealmAddressPaper.heldAddress(player.getOffhandItem())!=null
                    && player.level() instanceof ServerLevel gatewayLevel
                    && com.ourmagic.magic.ritual.WorldRituals.aimsAtRealmGateway(gatewayLevel,player);
            if(player.getMainHandItem()!=stack||(!player.getOffhandItem().isEmpty()&&!addressException)){
                player.displayClientMessage(Component.literal("Staff casting requires both hands. Only realm address paper is allowed when activating a Realm Gateway.").withStyle(ChatFormatting.RED),true);
                return false;
            }
        }
        Level level = player.level();
        if (MagicStatusEffects.isSilenced(player)) {
            player.displayClientMessage(Component.literal("Your magic is silenced.").withStyle(ChatFormatting.DARK_PURPLE), true);
            return false;
        }
        if (level instanceof ServerLevel serverLevel && WorldWards.isMagicSuppressedAt(serverLevel, player.blockPosition())) {
            PlayerTitles.show(player,
                    Component.literal("Magic Suppressed").withStyle(ChatFormatting.DARK_PURPLE),
                    Component.literal("This ward suppresses your magic.").withStyle(ChatFormatting.LIGHT_PURPLE),
                    5, 35, 10);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.35D, 0.35D, 0.35D, 0.02D);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.35F, 1.45F);
            return false;
        }

        WandTemplates.ensureInitialized(stack, stack.is(ModItems.ADMIN_WAND.get()));
        WandData data = WandData.read(stack);
        Spell spell = SpellRegistry.get(data.activeSpell());
        if (spell == null) {
            player.displayClientMessage(Component.translatable("message.ourmagic.unsupported_spell", data.activeSpell()).withStyle(ChatFormatting.RED), false);
            return false;
        }

        if (data.cooldownUntil() > level.getGameTime()) {
            return false;
        }

        if (com.ourmagic.magic.creation.SustainedCasting.active(player)) {
            com.ourmagic.magic.creation.SustainedCasting.cancel(player, "Cancelled");
            return true;
        }
        if (spell instanceof com.ourmagic.magic.creation.CreationSpell creation) return creation.cast(level, player, stack, data);
        PlayerChanting.Bonus chantingBonus = PlayerChanting.currentBonus(player, spell).orElse(null);
        PlayerMana mana = PlayerMana.get(player);
        int manaCost = data.activeManaCost();
        if (chantingBonus != null) {
            manaCost = Math.max(1, Math.round(manaCost * chantingBonus.manaCostMultiplier()));
        }
        int cooldownTicks = data.activeCooldownTicks();
        if (level instanceof ServerLevel ritualLevel) {
            var ritual = data.activeSpell().equals("ritual@point")
                    ? com.ourmagic.magic.ritual.WorldRituals.tryUniversal(ritualLevel,player,manaCost)
                    : data.activeSpell().equals("transmute@block")
                    ? com.ourmagic.magic.ritual.WorldRituals.tryTransmute(ritualLevel, player, manaCost)
                    : com.ourmagic.magic.ritual.WorldRituals.tryOtherRitual(ritualLevel,player,data.activeSpell(),manaCost);
            if (ritual.isPresent()) {
                if (ritual.get()) {
                    if (chantingBonus != null) PlayerChanting.consume(player, spell);
                    if(stack.getItem() instanceof StaffItem){
                        stack.getOrCreateTag().putLong("OurMagicStaffCastTick",ritualLevel.getGameTime());
                        stack.getOrCreateTag().putString("OurMagicStaffCastShape",SpellRegistry.shapeKey(data.activeSpell()));
                    }
                    data.setCooldownUntil(player.level().getGameTime() + cooldownTicks);
                    data.save(stack);
                    player.getInventory().setChanged();
                    player.getCooldowns().addCooldown(stack.getItem(), cooldownTicks);
                }
                return ritual.get();
            }
        }
        if (!player.getAbilities().instabuild && !mana.has(manaCost)) {
            player.displayClientMessage(Component.translatable("message.ourmagic.no_mana").withStyle(ChatFormatting.RED), true);
            return false;
        }

        float castMultiplier = focusMultiplier * (chantingBonus == null ? 1.0F : chantingBonus.powerMultiplier());
        boolean cast = spell.cast(level, player, stack, data, castMultiplier);
        if (cast) {
            if (chantingBonus != null) {
                PlayerChanting.consume(player, spell);
            }
            if (!player.getAbilities().instabuild) {
                mana.spend(manaCost);
                ModNetwork.syncMana(player, mana);
            }
            int xp = Math.max(1, Math.round(5 * data.xpMultiplier()));
            int levelsGained = data.addActiveSpellXp(xp);
            int magicLevelsGained = mana.addMagicXp(Math.max(1, Math.round(xp * 0.10F)));
            if (levelsGained > 0) {
                celebrateSpellLevelUp(player, data.activeSpellName());
            }
            if (magicLevelsGained > 0) {
                player.displayClientMessage(Component.literal("Your magic reached level " + mana.magicLevel() + ".").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            int wandLevelsGained = data.addWandXp(xp);
            if (wandLevelsGained > 0) {
                player.displayClientMessage(Component.literal("Your " + (data.isStaff() ? "staff" : "wand") + " reached level " + data.wandLevel() + ".").withStyle(ChatFormatting.GOLD), true);
            }
            ModNetwork.syncMana(player, mana);
            data.setCooldownUntil(level.getGameTime() + cooldownTicks);
            data.save(stack);
            if (stack.getItem() instanceof StaffItem) {
                stack.getOrCreateTag().putLong("OurMagicStaffCastTick", level.getGameTime());
                stack.getOrCreateTag().putString("OurMagicStaffCastShape", SpellRegistry.shapeKey(data.activeSpell()));
                if (level instanceof ServerLevel server) {
                    var forward = player.getLookAngle();
                    double cx = player.getX() + forward.x * 0.85;
                    double cz = player.getZ() + forward.z * 0.85;
                    for (int ring = 0; ring < 2; ring++) {
                        for (int i = 0; i < 18; i++) {
                            double angle = i * Math.PI * 2 / 18 + ring * 0.17;
                            double radius = 0.28 + ring * 0.16;
                            server.sendParticles(com.ourmagic.registry.ModParticles.ARCANE_SPARK.get(),
                                    cx + Math.cos(angle) * radius, player.getY() + 1.0 + ring * 0.32,
                                    cz + Math.sin(angle) * radius, 1, 0, 0.015, 0, 0);
                        }
                    }
                }
            }
            player.getInventory().setChanged();
            ModCriteriaTriggers.awardSpell(player, data.activeSpell());
            if (chantingBonus != null) {
                celebrateChant(player, chantingBonus.level());
            }
        }

        return cast;
    }

    private static boolean tryAddSpellSource(Level level, Player player, InteractionHand wandHand, ItemStack wand, WandData data) {
        InteractionHand sourceHand = wandHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack source = player.getItemInHand(sourceHand);
        boolean grimoire = source.is(com.ourmagic.registry.ModItems.GRIMOIRE.get()) && GrimoireItem.hasSelectedSpell(source);
        if (!grimoire && !isSpellPaper(source)) {
            return false;
        }

        if (level.isClientSide) {
            return true;
        }

        SpellInstance sourceSpell = grimoire ? GrimoireItem.selectedSpellInstance(source) : SpellInstance.fromItem(source);
        if (sourceSpell == null) {
            return true;
        }

        String spellKey = sourceSpell.key();
        Spell spell = SpellRegistry.get(spellKey);
        if (spell == null) {
            player.displayClientMessage(Component.literal("That spell source does not contain a valid spell.").withStyle(ChatFormatting.RED), false);
            return true;
        }
        if (SpellRegistry.isWardRecipe(spellKey)) {
            player.displayClientMessage(Component.literal("Wards belong on Ward Stones, not wands. Draw a Ward Diagram and cast it onto the stone.").withStyle(ChatFormatting.RED), false);
            return true;
        }

        if (!data.addSpell(sourceSpell)) {
            player.displayClientMessage(Component.literal("That " + (data.isStaff() ? "staff" : "wand") + " already knows " + sourceSpell.displayName()).withStyle(ChatFormatting.YELLOW), false);
            return true;
        }

        data.save(wand);
        if (!player.getAbilities().instabuild) {
            if (grimoire) {
                GrimoireItem.consumeMagicCharge(source);
            } else {
                source.shrink(1);
            }
        }
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) {
            ModCriteriaTriggers.awardSpell(serverPlayer, sourceSpell.key());
        }
        player.displayClientMessage(Component.literal("Added " + sourceSpell.displayName() + " to " + (data.isStaff() ? "staff" : "wand")).withStyle(ChatFormatting.AQUA), false);
        return true;
    }

    private static boolean isSpellPaper(ItemStack stack) {
        return stack.is(Items.PAPER)
                && stack.hasTag()
                && stack.getOrCreateTag().contains(CraftSpellPacket.TAG_SPELL_KEY);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        WandData data = WandData.read(stack);
        int spellCount = data.spells().size();
        tooltip.add(Component.literal(data.displayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Wand Level: " + data.wandLevel() + " XP " + data.wandXp() + "/" + data.wandXpToNextLevel()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Modifiers: " + data.usedWandModifierSlots() + "/" + data.wandModifierSlots()).withStyle(ChatFormatting.GRAY));
        appendModifierDetails(data, tooltip);

        if (spellCount > 1) {
            tooltip.add(Component.literal("Number of spells: " + spellCount).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Active: " + data.activeSpellName()).withStyle(ChatFormatting.DARK_AQUA));
            if (hasShiftDown()) {
                appendNbtTooltip(data, tooltip);
            } else {
                tooltip.add(Component.literal("Hold Shift to inspect wand NBT").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            tooltip.add(Component.literal("Spell: " + data.activeSpellName()).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Cost: " + data.activeManaCost() + " mana").withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.literal(String.format("Cooldown: %.1fs", data.activeCooldownTicks() / 20.0F)).withStyle(ChatFormatting.GOLD));
            if (hasShiftDown()) {
                appendNbtTooltip(data, tooltip);
            }
        }

        tooltip.add(Component.literal("Mana: Uses player pool").withStyle(ChatFormatting.BLUE));
        if (level != null && data.cooldownUntil() > level.getGameTime()) {
            float seconds = (data.cooldownUntil() - level.getGameTime()) / 20.0F;
            tooltip.add(Component.literal(String.format("Cooldown: %.1fs", seconds)).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.literal("Cooldown: Ready").withStyle(ChatFormatting.GREEN));
        }
        tooltip.add(Component.literal("Sneak + right click cycles spells").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(WandData.read(stack).displayName());
    }

    private static void appendNbtTooltip(WandData data, List<Component> tooltip) {
        tooltip.add(Component.literal("NBT").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("  template: " + data.template()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format("  power: %.2f", data.power())).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("  active_index: " + data.activeIndex()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("  spells:").withStyle(ChatFormatting.DARK_GRAY));
        int spellCount = data.spells().size();
        int maxOffset = Math.max(0, spellCount - SPELL_TOOLTIP_WINDOW);
        int offset = Math.min(tooltipScrollOffset(), maxOffset);
        int end = Math.min(spellCount, offset + SPELL_TOOLTIP_WINDOW);
        for (int i = offset; i < end; i++) {
            WandData.WandSpellData spell = data.spells().get(i);
            ChatFormatting color = i == data.activeIndex() ? ChatFormatting.AQUA : ChatFormatting.GRAY;
            tooltip.add(Component.literal("    [" + i + "] " + spell.key() + " lvl=" + spell.level() + " xp=" + spell.xp() + "/" + spell.xpToNextLevel() + " pts=" + spell.attributePoints() + " cost=" + spell.manaCost() + " cooldown=" + spell.cooldownTicks() + " upgrades=c" + spell.chaining() + "/m" + spell.multistrike() + "/range" + spell.range() + "/radius" + spell.radius() + "/d" + spell.duration()).withStyle(color));
        }
        if (spellCount > SPELL_TOOLTIP_WINDOW) {
            tooltip.add(Component.literal("  showing " + (offset + 1) + "-" + end + " of " + spellCount + " | Shift + mouse wheel").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    protected static void appendModifierDetails(WandData data, List<Component> tooltip) {
        if (data.modifiers().isEmpty()) return;
        Boolean ctrl = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> com.ourmagic.client.ClientTooltipInput.hasControlDown());
        boolean expanded = Boolean.TRUE.equals(ctrl);
        data.modifiers().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry -> {
            String key = entry.getKey();
            int rank = entry.getValue();
            var material = com.ourmagic.wand.WandMaterialModifier.byKey(key);
            String name = WandModifier.byKey(key).map(WandModifier::displayName)
                    .orElseGet(() -> material.map(com.ourmagic.wand.WandMaterialModifier::displayName).orElse(key));
            tooltip.add(Component.literal("  " + name + (material.isPresent() ? "" : " " + rank)).withStyle(ChatFormatting.DARK_AQUA));
            if (!expanded) return;
            String effect = switch (key) {
                case "hardness" -> "+" + (10 * rank) + "% spell duration";
                case "haste" -> "-" + Math.min(65, 8 * rank) + "% cooldown";
                case "focus" -> "-" + Math.min(65, 6 * rank) + "% mana cost; +" + (5 * rank) + "% range";
                case "potency" -> "+" + (12 * rank) + "% spell damage" + (data.isStaff() ? String.format(java.util.Locale.ROOT, "; +%.1f melee damage", 0.6 * rank) : "");
                case "elasticity" -> "+" + (10 * rank) + "% spell radius";
                case "wisdom" -> "+" + (15 * rank) + "% XP gained";
                case "rotten_flesh" -> data.isStaff() ? "+5% spell and melee damage" : "+5% spell damage";
                case "spider_eye" -> "+3% spell damage";
                default -> material.map(com.ourmagic.wand.WandMaterialModifier::effect).orElse("Effect not defined");
            };
            tooltip.add(Component.literal("    " + effect).withStyle(key.equals("gunpowder") ? ChatFormatting.RED : ChatFormatting.GREEN));
        });
        if (!expanded) tooltip.add(Component.literal("Hold Ctrl for modifier effects").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static boolean hasShiftDown() {
        Boolean shiftDown = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> com.ourmagic.client.ClientTooltipInput.hasShiftDown());
        return Boolean.TRUE.equals(shiftDown);
    }

    private static int tooltipScrollOffset() {
        Integer offset = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> com.ourmagic.client.ClientTooltipInput.scrollOffset());
        return offset == null ? 0 : Math.max(0, offset);
    }

    private static void celebrateSpellLevelUp(ServerPlayer player, String spellName) {
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1.2D, player.getZ(), 45, 0.55D, 0.75D, 0.55D, 0.08D);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0D, player.getZ(), 35, 0.6D, 0.7D, 0.6D, 0.04D);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.7F, 1.25F);
        }

        Component message = Component.literal("Your " + spellName + " has leveled up!").withStyle(ChatFormatting.GOLD);
        PlayerTitles.show(player, message);
        player.displayClientMessage(message, true);
    }

    private static void celebrateChant(ServerPlayer player, int level) {
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.0D, player.getZ(), 20 + level * 10, 0.45D, 0.65D, 0.45D, 0.03D);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.65F, 1.0F + level * 0.08F);
        }
        player.displayClientMessage(Component.literal("Chant level " + level + " empowered the spell.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }
}
