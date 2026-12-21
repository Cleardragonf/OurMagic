package com.ourmagic.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.ourmagic.item.WardDiagramItem;
import com.ourmagic.magic.ArcaneKnowledgeBook;
import com.ourmagic.magic.Spell;
import com.ourmagic.magic.SpellInstance;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.spell.runtime.MagicAllies;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.block.entity.WardStoneBlockEntity;
import com.ourmagic.registry.ModItems;
import com.ourmagic.wand.WandData;
import com.ourmagic.wand.WandTemplates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OurMagicCommands {
    private static final String WARD_PAYLOAD = "ward";
    private static final String DEFAULT_WARD_SHAPE = "ward_any";

    private OurMagicCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ourmagic")
                .then(Commands.literal("village").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("building")
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                List.of("arcane_tower", "runic_smithy", "alchemist_cottage", "guardian_barracks"), b))
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(c -> placeVillageBuilding(c.getSource(),
                                                        StringArgumentType.getString(c, "type"),
                                                        BlockPosArgument.getLoadedBlockPos(c, "pos"))))))));
        dispatcher.register(Commands.literal("ourmagic")
                .then(Commands.literal("village").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("shrine")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(c -> placeVillageShrine(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos")))))));
        dispatcher.register(Commands.literal("ourmagic")
                .then(Commands.literal("mana")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("setmax")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000000))
                                                .executes(c -> editMana(c.getSource(), EntityArgument.getPlayer(c, "target"), "setmax", IntegerArgumentType.getInteger(c, "amount"))))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000000000))
                                                .executes(c -> editMana(c.getSource(), EntityArgument.getPlayer(c, "target"), "set", IntegerArgumentType.getInteger(c, "amount"))))))
                        .then(Commands.literal("setregen")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000000000))
                                                .executes(c -> editMana(c.getSource(), EntityArgument.getPlayer(c, "target"), "setregen", IntegerArgumentType.getInteger(c, "amount"))))))
                        .then(Commands.literal("refill")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(c -> editMana(c.getSource(), EntityArgument.getPlayer(c, "target"), "refill", 0)))))
                .then(Commands.literal("wand")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> giveWand(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(context -> giveWand(context.getSource(), EntityArgument.getPlayer(context, "target")))))
                // Compatibility form used by shops/other mods: /ourmagic give wand <target>
                .then(Commands.literal("give")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("wand")
                                .executes(context -> giveWand(context.getSource(), context.getSource().getPlayerOrException()))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveWand(context.getSource(), EntityArgument.getPlayer(context, "target"))))))
                .then(Commands.literal("adminwand")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> giveAdminWand(context.getSource(), context.getSource().getPlayerOrException()))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveAdminWand(context.getSource(), EntityArgument.getPlayer(context, "target")))))
                .then(Commands.literal("spellwand")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("spell", StringArgumentType.greedyString())
                                .executes(context -> giveSpellWand(context.getSource(), context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "spell")))))
                .then(Commands.literal("addspell")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("spell", StringArgumentType.greedyString())
                                .executes(context -> addHeldSpell(context.getSource(), context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "spell")))))
                .then(Commands.literal("cancelcast")
                        .executes(context -> { com.ourmagic.magic.creation.SustainedCasting.cancel(context.getSource().getPlayerOrException(), "Cancelled"); return 1; }))
                .then(Commands.literal("arcane_book")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> dropArcaneKnowledgeBook(context.getSource(), context.getSource().getPlayerOrException(), false))
                        .then(Commands.argument("strong", BoolArgumentType.bool())
                                .executes(context -> dropArcaneKnowledgeBook(context.getSource(), context.getSource().getPlayerOrException(), BoolArgumentType.getBool(context, "strong")))))
                .then(Commands.literal("ally")
                        .executes(context -> listAllies(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.literal("list")
                                .executes(context -> listAllies(context.getSource(), context.getSource().getPlayerOrException())))
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> addAlly(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player")))))
                        .then(Commands.literal("mark")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> addAlly(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player")))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> removeAlly(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player")))))
                        .then(Commands.literal("unmark")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> removeAlly(context.getSource(), context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player")))))
                        .then(Commands.literal("clear")
                                .executes(context -> clearAllies(context.getSource(), context.getSource().getPlayerOrException()))))
                .then(Commands.literal("ward")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("stone")
                                .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.WARD_STONE.get()), "Ward Stone"))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveItem(context.getSource(), EntityArgument.getPlayer(context, "target"), new ItemStack(ModItems.WARD_STONE.get()), "Ward Stone"))))
                        .then(Commands.literal("converter")
                                .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.MAGIC_FLOW_CONVERTER.get()), "Magic Flow Converter"))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveItem(context.getSource(), EntityArgument.getPlayer(context, "target"), new ItemStack(ModItems.MAGIC_FLOW_CONVERTER.get()), "Magic Flow Converter"))))
                        .then(Commands.literal("rf_generator")
                                .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.CREATIVE_RF_GENERATOR.get()), "Creative RF Generator"))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveItem(context.getSource(), EntityArgument.getPlayer(context, "target"), new ItemStack(ModItems.CREATIVE_RF_GENERATOR.get()), "Creative RF Generator"))))
                        .then(Commands.literal("tuner")
                                .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.WARD_TUNER.get()), "Ward Tuner"))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> giveItem(context.getSource(), EntityArgument.getPlayer(context, "target"), new ItemStack(ModItems.WARD_TUNER.get()), "Ward Tuner"))))
                        .then(Commands.literal("perimeter")
                                .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.WARD_PERIMETER_STONE.get(), 32), "Ward Perimeter Stones"))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 6400))
                                        .executes(context -> giveItem(context.getSource(), context.getSource().getPlayerOrException(), new ItemStack(ModItems.WARD_PERIMETER_STONE.get(), IntegerArgumentType.getInteger(context, "count")), "Ward Perimeter Stones"))
                                        .then(Commands.argument("target", EntityArgument.player())
                                                .executes(context -> giveItem(context.getSource(), EntityArgument.getPlayer(context, "target"), new ItemStack(ModItems.WARD_PERIMETER_STONE.get(), IntegerArgumentType.getInteger(context, "count")), "Ward Perimeter Stones")))))
                        .then(Commands.literal("paper")
                                .then(Commands.argument("spell", StringArgumentType.greedyString())
                                        .executes(context -> giveWardPaper(context.getSource(), context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "spell")))))
                        .then(Commands.literal("diagram")
                                .then(Commands.argument("spell", StringArgumentType.greedyString())
                                        .executes(context -> giveWardPaper(context.getSource(), context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "spell")))))
                        .then(Commands.literal("apply")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("spell", StringArgumentType.greedyString())
                                                .executes(context -> applyWard(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"), context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "spell"))))))
                        .then(Commands.literal("clear")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> clearWard(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("info")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> wardInfo(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("outline")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(context -> wardOutline(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos")))))
                        .then(Commands.literal("biome")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("biome", ResourceLocationArgument.id())
                                                .executes(context -> wardBiome(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"), ResourceLocationArgument.getId(context, "biome"))))))
                        .then(Commands.literal("charge")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(context -> chargeWardStone(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"), IntegerArgumentType.getInteger(context, "amount"))))))
                        .then(Commands.literal("link")
                                .then(Commands.argument("ward", BlockPosArgument.blockPos())
                                        .then(Commands.argument("perimeter", BlockPosArgument.blockPos())
                                                .executes(context -> linkWardPerimeter(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "ward"), BlockPosArgument.getLoadedBlockPos(context, "perimeter"))))))
                        .then(Commands.literal("unlink")
                                .then(Commands.argument("perimeter", BlockPosArgument.blockPos())
                                        .executes(context -> unlinkWardPerimeter(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "perimeter")))))
                        .then(Commands.literal("count")
                                .executes(context -> wardCount(context.getSource())))));
    }

    private static int editMana(CommandSourceStack source, ServerPlayer target, String action, int amount) {
        var mana = com.ourmagic.mana.PlayerMana.get(target);
        switch (action) {
            case "setmax" -> mana.setMaxMana(amount);
            case "set" -> mana.setMana(amount);
            case "setregen" -> mana.setRegen(amount);
            case "refill" -> mana.setMana(mana.maxMana());
            default -> { return 0; }
        }
        com.ourmagic.network.ModNetwork.syncMana(target, mana);
        source.sendSuccess(() -> Component.literal(target.getGameProfile().getName() + ": "
                + mana.mana() + "/" + mana.maxMana() + " MP, +" + mana.regen() + " MP/s"), true);
        return 1;
    }

    private static int giveWand(CommandSourceStack source, ServerPlayer target) {
        ItemStack stack = new ItemStack(ModItems.WAND.get());
        WandTemplates.applyRandom(stack, RandomSource.create());
        target.getInventory().add(stack);
        source.sendSuccess(() -> Component.translatable("command.ourmagic.wand.given", target.getDisplayName()), true);
        return 1;
    }

    private static int giveAdminWand(CommandSourceStack source, ServerPlayer target) {
        ItemStack stack = new ItemStack(ModItems.ADMIN_WAND.get());
        WandTemplates.applyAdmin(stack);
        target.getInventory().add(stack);
        source.sendSuccess(() -> Component.translatable("command.ourmagic.admin_wand.given", target.getDisplayName()), true);
        return 1;
    }

    private static int addHeldSpell(CommandSourceStack source, ServerPlayer player, String key) {
        if (!source.hasPermission(2)) return 0;
        ItemStack held = player.getMainHandItem();
        Spell spell = SpellRegistry.get(key);
        if (!(held.getItem() instanceof com.ourmagic.item.WandItem) || spell == null || SpellRegistry.isWardRecipe(key)) {
            source.sendFailure(Component.literal("Hold a casting tool and specify a valid non-ward recipe."));
            return 0;
        }
        WandTemplates.ensureInitialized(held, held.is(ModItems.ADMIN_WAND.get()));
        WandData data = WandData.read(held);
        if (!data.addSpell(SpellInstance.roll(spell.key(), player.getRandom()))) {
            source.sendFailure(Component.literal("Spell already present or invalid."));
            return 0;
        }
        data.save(held);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        source.sendSuccess(() -> Component.literal("Added spell to held casting tool."), false);
        return 1;
    }

    private static int giveSpellWand(CommandSourceStack source, ServerPlayer target, String spellKey) {
        Spell spell = SpellRegistry.get(spellKey);
        if (spell == null) {
            source.sendFailure(Component.literal("Unknown spell recipe: " + spellKey));
            return 0;
        }
        if (SpellRegistry.isWardRecipe(spell.key())) {
            source.sendFailure(Component.literal("Ward recipes cannot be placed on wands. Use a Ward Diagram on a Ward Stone instead."));
            return 0;
        }

        ItemStack stack = new ItemStack(ModItems.WAND.get());
        SpellInstance instance = SpellInstance.roll(spell.key(), target.getRandom());
        new WandData("custom", "Custom Wand", 1.0F, java.util.List.of(new WandData.WandSpellData(instance.key(), instance.displayName(), instance.manaCost(), instance.cooldownTicks())), 0, 0).save(stack);
        target.getInventory().add(stack);
        source.sendSuccess(() -> Component.literal("Gave " + target.getGameProfile().getName() + " a wand with " + instance.displayName()), true);
        return 1;
    }

    private static int dropArcaneKnowledgeBook(CommandSourceStack source, ServerPlayer target, boolean strong) {
        ItemStack stack = ArcaneKnowledgeBook.create(target.getRandom(), strong);
        ItemEntity item = new ItemEntity(target.level(), target.getX(), target.getY() + 0.25D, target.getZ(), stack);
        item.setDefaultPickUpDelay();
        target.level().addFreshEntity(item);
        source.sendSuccess(() -> Component.literal("Dropped " + stack.getHoverName().getString() + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int addAlly(CommandSourceStack source, ServerPlayer owner, ServerPlayer ally) {
        if (MagicAllies.addAlly(owner, ally)) {
            source.sendSuccess(() -> Component.literal("Added " + ally.getGameProfile().getName() + " to your OurMagic ally list."), false);
            return 1;
        }
        source.sendFailure(Component.literal(ally.getGameProfile().getName() + " is already in your OurMagic ally list."));
        return 0;
    }

    private static int removeAlly(CommandSourceStack source, ServerPlayer owner, ServerPlayer ally) {
        if (MagicAllies.removeAlly(owner, ally)) {
            source.sendSuccess(() -> Component.literal("Removed " + ally.getGameProfile().getName() + " from your OurMagic ally list."), false);
            return 1;
        }
        source.sendFailure(Component.literal(ally.getGameProfile().getName() + " is not in your OurMagic ally list."));
        return 0;
    }

    private static int clearAllies(CommandSourceStack source, ServerPlayer owner) {
        int removed = MagicAllies.clearAllies(owner);
        source.sendSuccess(() -> Component.literal("Cleared " + removed + " OurMagic allies."), false);
        return removed;
    }

    private static int listAllies(CommandSourceStack source, ServerPlayer owner) {
        List<MagicAllies.AllyEntry> allies = MagicAllies.allies(owner);
        if (allies.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Your OurMagic ally list is empty."), false);
            return 0;
        }
        String names = String.join(", ", allies.stream().map(MagicAllies.AllyEntry::name).toList());
        source.sendSuccess(() -> Component.literal("OurMagic allies: " + names), false);
        return allies.size();
    }

    private static int giveItem(CommandSourceStack source, ServerPlayer target, ItemStack stack, String name) {
        int remaining = stack.getCount();
        while (remaining > 0) {
            ItemStack chunk = stack.copy();
            chunk.setCount(Math.min(remaining, stack.getMaxStackSize()));
            remaining -= chunk.getCount();
            if (!target.getInventory().add(chunk)) {
                target.drop(chunk, false);
            }
        }
        source.sendSuccess(() -> Component.literal("Gave " + name + " to " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int giveWardPaper(CommandSourceStack source, ServerPlayer target, String spellKey) {
        String resolvedSpellKey = normalizeWardSpellKey(spellKey);
        Spell spell = SpellRegistry.get(resolvedSpellKey);
        if (spell == null || !SpellRegistry.payloadParts(resolvedSpellKey).contains(WARD_PAYLOAD)) {
            source.sendFailure(Component.literal("Unknown ward spell recipe: " + spellKey + " (resolved to " + resolvedSpellKey + ")"));
            return 0;
        }

        ItemStack diagram = WardDiagramItem.create(SpellInstance.fixed(resolvedSpellKey));
        if (!target.getInventory().add(diagram)) {
            target.drop(diagram, false);
        }
        source.sendSuccess(() -> Component.literal("Gave ward diagram " + resolvedSpellKey + " to " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int applyWard(CommandSourceStack source, BlockPos pos, ServerPlayer owner, String spellKey) {
        ServerLevel level = source.getLevel();
        String resolvedSpellKey = normalizeWardSpellKey(spellKey);
        WorldWards.ApplyResult result = WorldWards.apply(level, pos, owner, SpellInstance.fixed(resolvedSpellKey));
        if (!result.success()) {
            source.sendFailure(Component.literal(result.message() + " (" + spellKey + " resolved to " + resolvedSpellKey + ")"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(result.message()), true);
        return 1;
    }

    private static String normalizeWardSpellKey(String input) {
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }

        String[] split = trimmed.split("@");
        String payloadSpec;
        String shapeSpec;
        if (split.length >= 3 && normalizeRecipeToken(split[0]).equals(WARD_PAYLOAD)) {
            payloadSpec = split[1];
            shapeSpec = joinRecipeTokens(split, 2);
        } else {
            payloadSpec = split[0];
            shapeSpec = split.length > 1 ? joinRecipeTokens(split, 1) : "";
        }

        List<String> payloads = new ArrayList<>();
        for (String rawPayload : payloadSpec.split("\\+")) {
            String payload = normalizeRecipeToken(rawPayload);
            if (!payload.isEmpty()) {
                payloads.add(payload);
            }
        }

        payloads.remove(WARD_PAYLOAD);
        payloads.add(0, WARD_PAYLOAD);

        String shape = shapeSpec.isEmpty() ? DEFAULT_WARD_SHAPE : normalizeWardShape(shapeSpec);
        return String.join("+", payloads) + "@" + shape;
    }

    private static String joinRecipeTokens(String[] tokens, int start) {
        List<String> parts = new ArrayList<>();
        for (int i = start; i < tokens.length; i++) {
            if (!tokens[i].isBlank()) {
                parts.add(tokens[i]);
            }
        }
        return String.join("_", parts);
    }

    private static String normalizeWardShape(String input) {
        String shape = normalizeRecipeToken(input);
        if (shape.isEmpty()) {
            return DEFAULT_WARD_SHAPE;
        }
        if (shape.startsWith("ward_")) {
            return shape;
        }
        if (shape.startsWith("player_") && shape.length() > "player_".length()) {
            return "ward_player_" + shape.substring("player_".length());
        }
        if (shape.startsWith("mob_") && shape.length() > "mob_".length()) {
            return "ward_mob_" + shape.substring("mob_".length());
        }
        if (shape.startsWith("entity_type_") && shape.length() > "entity_type_".length()) {
            return "ward_entity_type_" + shape.substring("entity_type_".length());
        }
        if (shape.startsWith("entity_") && shape.length() > "entity_".length()) {
            return "ward_entity_" + shape.substring("entity_".length());
        }
        return switch (shape) {
            case "any", "all", "everyone", "everything" -> "ward_any";
            case "non_allied", "non_ally", "nonallied", "not_allied", "enemy", "enemies" -> "ward_non_allied";
            case "hostile", "hostiles", "monster", "monsters" -> "ward_hostile";
            case "player", "players" -> "ward_players";
            case "ally", "allies", "friend", "friends", "friendly" -> "ward_allies";
            case "mob", "mobs" -> "ward_mobs";
            case "passive", "passives", "creature", "creatures" -> "ward_passive";
            case "animal", "animals" -> "ward_animals";
            default -> "ward_" + shape;
        };
    }

    private static String normalizeRecipeToken(String input) {
        return input.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s-]+", "_");
    }

    private static int clearWard(CommandSourceStack source, BlockPos pos) {
        boolean removed = WorldWards.clear(source.getLevel(), pos);
        if (!removed) {
            source.sendFailure(Component.literal("No ward is anchored at that Ward Stone."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Cleared ward at " + pos.toShortString()), true);
        return 1;
    }

    private static int wardInfo(CommandSourceStack source, BlockPos pos) {
        String message = WorldWards.describe(source.getLevel(), pos).orElse("No ward is anchored at that Ward Stone.");
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int wardOutline(CommandSourceStack source, BlockPos pos) {
        if (!WorldWards.showOutline(source.getLevel(), pos)) {
            source.sendFailure(Component.literal("No ward is anchored at that Ward Stone."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Displayed ward outline at " + pos.toShortString()), false);
        return 1;
    }

    private static int wardBiome(CommandSourceStack source, BlockPos pos, ResourceLocation biomeId) {
        WorldWards.ApplyResult result = WorldWards.setBiome(source.getLevel(), pos, biomeId);
        if (!result.success()) {
            source.sendFailure(Component.literal(result.message()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(result.message()), true);
        return 1;
    }

    private static int chargeWardStone(CommandSourceStack source, BlockPos pos, int amount) {
        ServerLevel level = source.getLevel();
        java.util.Optional<WardStoneBlockEntity> wardStone = WardStoneBlockEntity.getOrCreate(level, pos);
        if (wardStone.isEmpty()) {
            source.sendFailure(Component.literal("There is no Ward Stone at " + pos.toShortString() + "."));
            return 0;
        }
        int accepted = wardStone.get().receiveMagicFlow(amount, false);
        source.sendSuccess(() -> Component.literal("Added " + accepted + " Arcane Mana to Ward Stone. Stored "
                + wardStone.get().magicFlow() + "/" + wardStone.get().magicFlowCapacity() + " total Mana."), true);
        return accepted;
    }

    private static int linkWardPerimeter(CommandSourceStack source, BlockPos ward, BlockPos perimeter) {
        WorldWards.ApplyResult result = WorldWards.linkPerimeter(source.getLevel(), ward, perimeter);
        if (!result.success()) {
            source.sendFailure(Component.literal(result.message()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(result.message()), true);
        return 1;
    }

    private static int unlinkWardPerimeter(CommandSourceStack source, BlockPos perimeter) {
        if (!WorldWards.unlinkPerimeter(source.getLevel(), perimeter)) {
            source.sendFailure(Component.literal("That Ward Perimeter Stone was not linked."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Unlinked Ward Perimeter Stone at " + perimeter.toShortString()), true);
        return 1;
    }

    private static int wardCount(CommandSourceStack source) {
        int count = WorldWards.count(source.getLevel());
        source.sendSuccess(() -> Component.literal("Active world wards: " + count), false);
        return count;
    }

    // Development prototype: origin is the central Ward Stone position.
    // Preflight the entire footprint before changing any blocks.
    private static int placeVillageShrine(CommandSourceStack source, BlockPos origin) {
        return placeVillageShrine(source, origin, false);
    }

    public static int placeVillageShrine(CommandSourceStack source, BlockPos origin, boolean natural) {
        ServerLevel level = source.getLevel();
        java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> plan = new java.util.LinkedHashMap<>();
        var bricks = net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState();
        var chiseled = net.minecraft.world.level.block.Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        var lantern = net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                plan.put(origin.offset(x, -1, z), bricks);
            }
        }
        for (int x : new int[]{-2, 2}) {
            for (int z : new int[]{-2, 2}) {
                plan.put(origin.offset(x, 0, z), bricks);
                plan.put(origin.offset(x, 1, z), chiseled);
                plan.put(origin.offset(x, 2, z), lantern);
            }
        }
        plan.put(origin, com.ourmagic.registry.ModBlocks.WARD_STONE.get().defaultBlockState());
        List<BlockPos> perimeter = new ArrayList<>();
        for (int x : new int[]{-12, 12}) {
            for (int z : new int[]{-12, 12}) {
                BlockPos point = origin.offset(x, 0, z);
                perimeter.add(point);
                plan.put(point.below(), bricks);
                plan.put(point, com.ourmagic.registry.ModBlocks.WARD_PERIMETER_STONE.get().defaultBlockState());
            }
        }
        for (BlockPos pos : plan.keySet()) {
            if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)
                    || (!level.getBlockState(pos).isAir() && !(natural && pos.getY() == origin.getY() - 1
                        && com.ourmagic.magic.village.VillageBuildingGeneration.isVillageGround(level, pos)))) {
                source.sendFailure(Component.literal("Shrine needs a clear, loaded footprint: " + pos.toShortString()));
                return 0;
            }
        }
        for (var entry : plan.entrySet()) {
            level.setBlock(entry.getKey(), entry.getValue(), 3);
        }
        var settlementId = java.util.UUID.randomUUID();
        var result = WorldWards.enableVillageShrine(level, origin, settlementId);
        if (!result.success()) {
            source.sendFailure(Component.literal("Shrine placed, but reservation failed: " + result.message()));
            return 0;
        }
        var boundary = WorldWards.configureVillageBoundary(level, origin, settlementId, perimeter);
        if (!boundary.success()) {
            source.sendFailure(Component.literal("Shrine placed with default territory: " + boundary.message()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Village shrine and perimeter placed. " + boundary.message()), true);
        return 1;
    }

    public static int placeVillageBuilding(CommandSourceStack source, String type, BlockPos origin) {
        ServerLevel level = source.getLevel();
        int width, depth, height;
        net.minecraft.world.level.block.Block wall, roof, workstation;
        switch (type) {
            case "arcane_tower" -> {
                width = 7; depth = 7; height = 9;
                wall = net.minecraft.world.level.block.Blocks.STONE_BRICKS;
                roof = net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES;
                workstation = com.ourmagic.registry.ModBlocks.ARCANE_BOOKSHELF.get();
            }
            case "runic_smithy" -> {
                width = 9; depth = 7; height = 4;
                wall = net.minecraft.world.level.block.Blocks.COBBLESTONE;
                roof = net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES;
                workstation = net.minecraft.world.level.block.Blocks.SMITHING_TABLE;
            }
            case "alchemist_cottage" -> {
                width = 7; depth = 7; height = 4;
                wall = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
                roof = net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS;
                workstation = net.minecraft.world.level.block.Blocks.BREWING_STAND;
            }
            case "guardian_barracks" -> {
                width = 11; depth = 7; height = 4;
                wall = net.minecraft.world.level.block.Blocks.STONE_BRICKS;
                roof = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
                workstation = net.minecraft.world.level.block.Blocks.GRINDSTONE;
            }
            default -> {
                source.sendFailure(Component.literal("Unknown village building: " + type));
                return 0;
            }
        }
        // Match the local vanilla village biome without changing the building's function.
        var biome = level.getBiome(origin);
        var foundation = net.minecraft.world.level.block.Blocks.STONE_BRICKS;
        var accent = net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK;
        if (biome.is(net.minecraft.world.level.biome.Biomes.DESERT)) {
            foundation = net.minecraft.world.level.block.Blocks.SANDSTONE;
            wall = type.equals("alchemist_cottage") ? net.minecraft.world.level.block.Blocks.TERRACOTTA
                    : net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE;
            roof = net.minecraft.world.level.block.Blocks.CUT_SANDSTONE;
            accent = net.minecraft.world.level.block.Blocks.YELLOW_GLAZED_TERRACOTTA;
        } else if (biome.is(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS)) {
            foundation = net.minecraft.world.level.block.Blocks.STONE_BRICKS;
            wall = type.equals("alchemist_cottage") ? net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS
                    : net.minecraft.world.level.block.Blocks.STONE_BRICKS;
            roof = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
            accent = net.minecraft.world.level.block.Blocks.PACKED_ICE;
        } else if (biome.is(net.minecraft.world.level.biome.Biomes.TAIGA)
                || biome.is(net.minecraft.world.level.biome.Biomes.SNOWY_TAIGA)) {
            foundation = net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE;
            wall = type.equals("alchemist_cottage") ? net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS
                    : net.minecraft.world.level.block.Blocks.MOSSY_STONE_BRICKS;
            roof = net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS;
        } else if (biome.is(net.minecraft.world.level.biome.Biomes.SAVANNA)
                || biome.is(net.minecraft.world.level.biome.Biomes.SAVANNA_PLATEAU)) {
            foundation = net.minecraft.world.level.block.Blocks.COBBLESTONE;
            wall = type.equals("alchemist_cottage") ? net.minecraft.world.level.block.Blocks.ACACIA_PLANKS
                    : net.minecraft.world.level.block.Blocks.ORANGE_TERRACOTTA;
            roof = net.minecraft.world.level.block.Blocks.ACACIA_PLANKS;
            accent = net.minecraft.world.level.block.Blocks.WAXED_COPPER_BLOCK;
        }
        var plan = new java.util.LinkedHashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                plan.put(origin.offset(x, -1, z), foundation.defaultBlockState());
                for (int y = 0; y < height; y++) {
                    boolean edge = x == 0 || z == 0 || x == width - 1 || z == depth - 1;
                    boolean entrance = z == 0 && x == width / 2 && y < 2;
                    boolean window = y == 2 && ((x == 0 || x == width - 1) && z == depth / 2
                            || z == depth - 1 && x == width / 2);
                    var block = y == height - 1 ? roof : edge && !entrance
                            ? (window ? net.minecraft.world.level.block.Blocks.GLASS : wall)
                            : net.minecraft.world.level.block.Blocks.AIR;
                    plan.put(origin.offset(x, y, z), block.defaultBlockState());
                }
            }
        }
        plan.put(origin.offset(2, 0, depth - 2), workstation.defaultBlockState());
        plan.put(origin.offset(width - 2, 0, depth - 2), net.minecraft.world.level.block.Blocks.LANTERN.defaultBlockState());
        if (type.equals("arcane_tower")) {
            plan.put(origin.offset(width / 2, height, depth / 2), accent.defaultBlockState());
        }
        for (BlockPos pos : plan.keySet()) {
            if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)
                    || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).isAir()) {
                source.sendFailure(Component.literal("Building requires a clear footprint: " + pos.toShortString()));
                return 0;
            }
        }
        for (var entry : plan.entrySet()) {
            if (!entry.getValue().isAir()) level.setBlock(entry.getKey(), entry.getValue(), 3);
        }
        if (type.equals("guardian_barracks")) {
            com.ourmagic.magic.village.VillageGuardRoster.register(level, origin);
        }
        source.sendSuccess(() -> Component.literal("Placed village building prototype: " + type), true);
        return 1;
    }
}
