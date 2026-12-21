package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import com.ourmagic.item.GuideBookItem;
import com.ourmagic.item.CrystalDriveItem;
import com.ourmagic.item.GrimoireItem;
import com.ourmagic.item.MagicLinkerItem;
import com.ourmagic.item.SpellFocusItem;
import com.ourmagic.item.WandItem;
import com.ourmagic.item.WardDiagramItem;
import com.ourmagic.item.WardTunerItem;
import com.ourmagic.item.WardBookItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, OurMagic.MOD_ID);

    public static final RegistryObject<Item> RUNIC_CHALK = ITEMS.register("runic_chalk", () -> new com.ourmagic.item.RunicChalkItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SCHEMATIC = ITEMS.register("schematic", () -> new com.ourmagic.item.SchematicItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MAGICAL_CHEST = ITEMS.register("magical_chest", () -> new com.ourmagic.item.MagicalChestItem(ModBlocks.MAGICAL_CHEST.get(), new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> STAFF = ITEMS.register("staff", () -> new com.ourmagic.item.StaffItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WAND = ITEMS.register("wand", () -> new WandItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ADMIN_WAND = ITEMS.register("admin_wand", () -> new WandItem(new Item.Properties().stacksTo(1), true));
    public static final RegistryObject<Item> SPELL_FOCUS = ITEMS.register("spell_focus", () -> new SpellFocusItem(new Item.Properties()));
    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire", () -> new GrimoireItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book", () -> new GuideBookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GUIDE_BOOK_2 = ITEMS.register("guide_book_2", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 1));
    public static final RegistryObject<Item> GUIDE_BOOK_3 = ITEMS.register("guide_book_3", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 2));
    public static final RegistryObject<Item> GUIDE_BOOK_4 = ITEMS.register("guide_book_4", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 3));
    public static final RegistryObject<Item> GUIDE_BOOK_5 = ITEMS.register("guide_book_5", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 4));
    public static final RegistryObject<Item> GUIDE_BOOK_6 = ITEMS.register("guide_book_6", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 5));
    public static final RegistryObject<Item> WARD_BOOK = ITEMS.register("ward_book", () -> new WardBookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WARD_TUNER = ITEMS.register("ward_tuner", () -> new WardTunerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WARD_DIAGRAM = ITEMS.register("ward_diagram", () -> new WardDiagramItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MAGIC_LINKER = ITEMS.register("magic_linker", () -> new MagicLinkerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CRACKED_CRYSTAL_DRIVE = ITEMS.register("cracked_crystal_drive", () -> new CrystalDriveItem(new Item.Properties(), 4_096));
    public static final RegistryObject<Item> CLEAR_CRYSTAL_DRIVE = ITEMS.register("clear_crystal_drive", () -> new CrystalDriveItem(new Item.Properties(), 16_384));
    public static final RegistryObject<Item> RESONANT_CRYSTAL_DRIVE = ITEMS.register("resonant_crystal_drive", () -> new CrystalDriveItem(new Item.Properties(), 65_536));
    public static final RegistryObject<Item> LIGHTNING_TALISMAN = ITEMS.register("lightning_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ANCHOR_TALISMAN = ITEMS.register("anchor_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SEEKER_TALISMAN = ITEMS.register("seeker_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WAYPOINT_TALISMAN = ITEMS.register("waypoint_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MASON_TALISMAN = ITEMS.register("mason_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PULSE_TALISMAN = ITEMS.register("pulse_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STORMCALL_TALISMAN = ITEMS.register("stormcall_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CONFLUX_TALISMAN = ITEMS.register("conflux_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SANCTUARY_TALISMAN = ITEMS.register("sanctuary_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BEACON_TALISMAN = ITEMS.register("beacon_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MAGNET_TALISMAN = ITEMS.register("magnet_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TIDE_TALISMAN = ITEMS.register("tide_talisman", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TEMPORARY_SHIELD = ITEMS.register("temporary_shield", () -> new BlockItem(ModBlocks.TEMPORARY_SHIELD.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARD_STONE = ITEMS.register("ward_stone", () -> new BlockItem(ModBlocks.WARD_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARD_CRAFTER = ITEMS.register("ward_crafter", () -> new BlockItem(ModBlocks.WARD_CRAFTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> MAGIC_FLOW_CONVERTER = ITEMS.register("magic_flow_converter", () -> new BlockItem(ModBlocks.MAGIC_FLOW_CONVERTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> MAGIC_BATTERY = ITEMS.register("magic_battery", () -> new BlockItem(ModBlocks.MAGIC_BATTERY.get(), new Item.Properties()));
    public static final RegistryObject<Item> MAGIC_RELAY = ITEMS.register("magic_relay", () -> new BlockItem(ModBlocks.MAGIC_RELAY.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_QUARRY = ITEMS.register("arcane_quarry", () -> new BlockItem(ModBlocks.ARCANE_QUARRY.get(), new Item.Properties()));
    public static final RegistryObject<Item> QUARRY_MARKER = ITEMS.register("quarry_marker", () -> new BlockItem(ModBlocks.QUARRY_MARKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRYSTAL_DRIVE_BAY = ITEMS.register("crystal_drive_bay", () -> new BlockItem(ModBlocks.CRYSTAL_DRIVE_BAY.get(), new Item.Properties()));
    public static final RegistryObject<Item> QUANTUM_STORAGE_CORE = ITEMS.register("quantum_storage_core", () -> new BlockItem(ModBlocks.QUANTUM_STORAGE_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_ACCUMULATOR = ITEMS.register("arcane_accumulator", () -> new BlockItem(ModBlocks.ARCANE_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> DARK_ACCUMULATOR = ITEMS.register("dark_accumulator", () -> new BlockItem(ModBlocks.DARK_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> FIRE_ACCUMULATOR = ITEMS.register("fire_accumulator", () -> new BlockItem(ModBlocks.FIRE_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> WATER_ACCUMULATOR = ITEMS.register("water_accumulator", () -> new BlockItem(ModBlocks.WATER_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> EARTH_ACCUMULATOR = ITEMS.register("earth_accumulator", () -> new BlockItem(ModBlocks.EARTH_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> LIFE_ACCUMULATOR = ITEMS.register("life_accumulator", () -> new BlockItem(ModBlocks.LIFE_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> STORM_ACCUMULATOR = ITEMS.register("storm_accumulator", () -> new BlockItem(ModBlocks.STORM_ACCUMULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> CREATIVE_RF_GENERATOR = ITEMS.register("creative_rf_generator", () -> new BlockItem(ModBlocks.CREATIVE_RF_GENERATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARD_PERIMETER_STONE = ITEMS.register("ward_perimeter_stone", () -> new BlockItem(ModBlocks.WARD_PERIMETER_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> TELEPORT_PORTAL = ITEMS.register("teleport_portal", () -> new BlockItem(ModBlocks.TELEPORT_PORTAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARLOCK_SPAWN_EGG = ITEMS.register("warlock_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.WARLOCK, 0x2A1734, 0xC66CFF, new Item.Properties()));

    public static final RegistryObject<Item> ARCANE_BOOKSHELF = ITEMS.register("arcane_bookshelf", () -> new BlockItem(ModBlocks.ARCANE_BOOKSHELF.get(), new Item.Properties()));

    public static final RegistryObject<Item> SPRUCE_ARCANE_BOOKSHELF = ITEMS.register("spruce_arcane_bookshelf", () -> new BlockItem(ModBlocks.SPRUCE_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> BIRCH_ARCANE_BOOKSHELF = ITEMS.register("birch_arcane_bookshelf", () -> new BlockItem(ModBlocks.BIRCH_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> JUNGLE_ARCANE_BOOKSHELF = ITEMS.register("jungle_arcane_bookshelf", () -> new BlockItem(ModBlocks.JUNGLE_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> ACACIA_ARCANE_BOOKSHELF = ITEMS.register("acacia_arcane_bookshelf", () -> new BlockItem(ModBlocks.ACACIA_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> DARK_OAK_ARCANE_BOOKSHELF = ITEMS.register("dark_oak_arcane_bookshelf", () -> new BlockItem(ModBlocks.DARK_OAK_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> MANGROVE_ARCANE_BOOKSHELF = ITEMS.register("mangrove_arcane_bookshelf", () -> new BlockItem(ModBlocks.MANGROVE_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHERRY_ARCANE_BOOKSHELF = ITEMS.register("cherry_arcane_bookshelf", () -> new BlockItem(ModBlocks.CHERRY_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> BAMBOO_ARCANE_BOOKSHELF = ITEMS.register("bamboo_arcane_bookshelf", () -> new BlockItem(ModBlocks.BAMBOO_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRIMSON_ARCANE_BOOKSHELF = ITEMS.register("crimson_arcane_bookshelf", () -> new BlockItem(ModBlocks.CRIMSON_ARCANE_BOOKSHELF.get(), new Item.Properties()));
    public static final RegistryObject<Item> WARPED_ARCANE_BOOKSHELF = ITEMS.register("warped_arcane_bookshelf", () -> new BlockItem(ModBlocks.WARPED_ARCANE_BOOKSHELF.get(), new Item.Properties()));

    public static final RegistryObject<Item> APPLE_SLICES = ITEMS.register("apple_slices", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> CARROT_SALAD = ITEMS.register("carrot_salad", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> BERRY_MIX = ITEMS.register("berry_mix", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationMod(0.4F).build())));
    public static final RegistryObject<Item> HEARTY_SANDWICH = ITEMS.register("hearty_sandwich", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(9).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> CHICKEN_SANDWICH = ITEMS.register("chicken_sandwich", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> FISH_SANDWICH = ITEMS.register("fish_sandwich", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> HONEY_TOAST = ITEMS.register("honey_toast", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> POTATO_HASH = ITEMS.register("potato_hash", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> ROASTED_VEGETABLES = ITEMS.register("roasted_vegetables", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> BERRY_PASTRY = ITEMS.register("berry_pastry", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationMod(0.5F).build())));
    public static final RegistryObject<Item> PUMPKIN_BREAD = ITEMS.register("pumpkin_bread", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> TRAIL_MIX = ITEMS.register("trail_mix", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build())));

    public static final RegistryObject<Item> CUTTING_BOARD = ITEMS.register("cutting_board", () -> new BlockItem(ModBlocks.CUTTING_BOARD.get(), new Item.Properties()));
    public static final RegistryObject<Item> KITCHEN_KNIFE = ITEMS.register("kitchen_knife", () -> new Item(new Item.Properties().durability(128)));

    public static final RegistryObject<Item> CARROT_SLICES = ITEMS.register("carrot_slices", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> BREAD_SLICES = ITEMS.register("bread_slices", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> POTATO_SLICES = ITEMS.register("potato_slices", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BEETROOT_SLICES = ITEMS.register("beetroot_slices", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> STOVE = ITEMS.register("stove", () -> new BlockItem(ModBlocks.STOVE.get(), new Item.Properties()));

    public static final RegistryObject<Item> COOKING_POT = ITEMS.register("cooking_pot", () -> new BlockItem(ModBlocks.COOKING_POT.get(), new Item.Properties()));
    public static final RegistryObject<Item> VEGETABLE_SOUP = ITEMS.register("vegetable_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> BEEF_STEW = ITEMS.register("beef_stew", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(10).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> CHICKEN_SOUP = ITEMS.register("chicken_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> FISH_STEW = ITEMS.register("fish_stew", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> FOREST_MUSHROOM_SOUP = ITEMS.register("forest_mushroom_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationMod(0.7F).build())));
    public static final RegistryObject<Item> POTATO_SOUP = ITEMS.register("potato_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(0.7F).build())));

    public static final RegistryObject<Item> SKILLET = ITEMS.register("skillet", () -> new BlockItem(ModBlocks.SKILLET.get(), new Item.Properties()));
    public static final RegistryObject<Item> FRIED_EGG = ITEMS.register("fried_egg", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> CRISPY_POTATOES = ITEMS.register("crispy_potatoes", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> SEARED_STEAK = ITEMS.register("seared_steak", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> FRIED_FISH = ITEMS.register("fried_fish", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> GRILLED_CARROT = ITEMS.register("grilled_carrot", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> FRIED_MUSHROOM = ITEMS.register("fried_mushroom", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.6F).build())));
    public static final RegistryObject<Item> COOKBOOK = ITEMS.register("cookbook", () -> new com.ourmagic.item.CookbookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> TOMATO = ITEMS.register("tomato", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> TOMATO_SEEDS = ITEMS.register("tomato_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.TOMATO_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> ONION = ITEMS.register("onion", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> ONION_SEEDS = ITEMS.register("onion_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.ONION_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> CABBAGE = ITEMS.register("cabbage", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> CABBAGE_SEEDS = ITEMS.register("cabbage_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.CABBAGE_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> LETTUCE = ITEMS.register("lettuce", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> LETTUCE_SEEDS = ITEMS.register("lettuce_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.LETTUCE_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> CORN = ITEMS.register("corn", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> CORN_SEEDS = ITEMS.register("corn_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.CORN_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> CUCUMBER = ITEMS.register("cucumber", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> CUCUMBER_SEEDS = ITEMS.register("cucumber_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.CUCUMBER_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRELLIS = ITEMS.register("trellis", () -> new BlockItem(ModBlocks.TRELLIS.get(), new Item.Properties()));
    public static final RegistryObject<Item> APPLE_FRUIT_LEAVES = ITEMS.register("apple_fruit_leaves", () -> new BlockItem(ModBlocks.APPLE_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> PEAR = ITEMS.register("pear", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> PEAR_FRUIT_LEAVES = ITEMS.register("pear_fruit_leaves", () -> new BlockItem(ModBlocks.PEAR_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHERRY = ITEMS.register("cherry", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> CHERRY_FRUIT_LEAVES = ITEMS.register("cherry_fruit_leaves", () -> new BlockItem(ModBlocks.CHERRY_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> PEACH = ITEMS.register("peach", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> PEACH_FRUIT_LEAVES = ITEMS.register("peach_fruit_leaves", () -> new BlockItem(ModBlocks.PEACH_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> ORANGE = ITEMS.register("orange", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> ORANGE_FRUIT_LEAVES = ITEMS.register("orange_fruit_leaves", () -> new BlockItem(ModBlocks.ORANGE_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> LEMON = ITEMS.register("lemon", () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(0.3F).build())));
    public static final RegistryObject<Item> LEMON_FRUIT_LEAVES = ITEMS.register("lemon_fruit_leaves", () -> new BlockItem(ModBlocks.LEMON_FRUIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> APPLE_SAPLING = ITEMS.register("apple_sapling", () -> new BlockItem(ModBlocks.APPLE_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> PEAR_SAPLING = ITEMS.register("pear_sapling", () -> new BlockItem(ModBlocks.PEAR_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHERRY_SAPLING = ITEMS.register("cherry_sapling", () -> new BlockItem(ModBlocks.CHERRY_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> PEACH_SAPLING = ITEMS.register("peach_sapling", () -> new BlockItem(ModBlocks.PEACH_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> ORANGE_SAPLING = ITEMS.register("orange_sapling", () -> new BlockItem(ModBlocks.ORANGE_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> LEMON_SAPLING = ITEMS.register("lemon_sapling", () -> new BlockItem(ModBlocks.LEMON_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> GARLIC = ITEMS.register("garlic", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GARLIC_SEEDS = ITEMS.register("garlic_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.GARLIC_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> BASIL = ITEMS.register("basil", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BASIL_SEEDS = ITEMS.register("basil_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.BASIL_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSEMARY = ITEMS.register("rosemary", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ROSEMARY_SEEDS = ITEMS.register("rosemary_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.ROSEMARY_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> MINT = ITEMS.register("mint", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MINT_SEEDS = ITEMS.register("mint_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.MINT_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> GINGER = ITEMS.register("ginger", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GINGER_SEEDS = ITEMS.register("ginger_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.GINGER_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHILI_PEPPER = ITEMS.register("chili_pepper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHILI_PEPPER_SEEDS = ITEMS.register("chili_pepper_seeds", () -> new net.minecraft.world.item.ItemNameBlockItem(ModBlocks.CHILI_PEPPER_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> BASIL_GARDEN_SOUP = ITEMS.register("basil_garden_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.75F).build())));
    public static final RegistryObject<Item> ROSEMARY_BEEF_STEW = ITEMS.register("rosemary_beef_stew", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(11).saturationMod(0.85F).build())));
    public static final RegistryObject<Item> MINT_FOREST_SOUP = ITEMS.register("mint_forest_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.8F).build())));
    public static final RegistryObject<Item> CHILI_FISH_STEW = ITEMS.register("chili_fish_stew", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(9).saturationMod(0.75F).build())));
    public static final RegistryObject<Item> GARLIC_CHICKEN_SOUP = ITEMS.register("garlic_chicken_soup", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(9).saturationMod(0.8F).build())));
    public static final RegistryObject<Item> GINGER_VEGETABLE_BROTH = ITEMS.register("ginger_vegetable_broth", () -> new com.ourmagic.item.SoupItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationMod(0.8F).build())));
    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
