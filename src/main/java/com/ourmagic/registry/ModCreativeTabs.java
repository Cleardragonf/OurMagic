package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import com.ourmagic.wand.WandTemplates;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OurMagic.MOD_ID);

    public static final RegistryObject<CreativeModeTab> OURMAGIC = TABS.register("ourmagic", () -> CreativeModeTab.builder()
            .title(Component.literal("OurMagic"))
            .icon(() -> WandTemplates.applyRandom(new ItemStack(ModItems.WAND.get()), RandomSource.create(1L)))
            .displayItems((parameters, output) -> {
                output.accept(WandTemplates.applyRandom(new ItemStack(ModItems.WAND.get()), RandomSource.create(2L)));
                output.accept(WandTemplates.applyAdmin(new ItemStack(ModItems.ADMIN_WAND.get())));
                output.accept(WandTemplates.apply(new ItemStack(ModItems.STAFF.get()), WandTemplates.STAFF_TEMPLATE));
                output.accept(ModItems.SPELL_FOCUS.get());
                output.accept(ModItems.RUNIC_CHALK.get());
                output.accept(ModItems.GRIMOIRE.get());
                output.accept(ModItems.ARCANE_BOOKSHELF.get());
                output.accept(ModItems.SPRUCE_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.BIRCH_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.JUNGLE_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.ACACIA_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.DARK_OAK_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.MANGROVE_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.CHERRY_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.BAMBOO_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.CRIMSON_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.WARPED_ARCANE_BOOKSHELF.get());
                output.accept(ModItems.GUIDE_BOOK.get());
                output.accept(ModItems.GUIDE_BOOK_2.get());
                output.accept(ModItems.GUIDE_BOOK_3.get());
                output.accept(ModItems.GUIDE_BOOK_4.get());
                output.accept(ModItems.GUIDE_BOOK_5.get());
                output.accept(ModItems.GUIDE_BOOK_6.get());
                output.accept(ModItems.WARD_BOOK.get());
                output.accept(ModItems.WARD_TUNER.get());
                output.accept(ModItems.WARD_DIAGRAM.get());
                output.accept(ModItems.MAGICAL_CHEST.get());
                output.accept(ModItems.MAGIC_LINKER.get());
                output.accept(ModItems.CRACKED_CRYSTAL_DRIVE.get());
                output.accept(ModItems.CLEAR_CRYSTAL_DRIVE.get());
                output.accept(ModItems.RESONANT_CRYSTAL_DRIVE.get());
                output.accept(ModItems.LIGHTNING_TALISMAN.get());
                output.accept(ModItems.ANCHOR_TALISMAN.get());
                output.accept(ModItems.SEEKER_TALISMAN.get());
                output.accept(ModItems.WAYPOINT_TALISMAN.get());
                output.accept(ModItems.MASON_TALISMAN.get());
                output.accept(ModItems.PULSE_TALISMAN.get());
                output.accept(ModItems.STORMCALL_TALISMAN.get());
                output.accept(ModItems.CONFLUX_TALISMAN.get());
                output.accept(ModItems.SANCTUARY_TALISMAN.get());
                output.accept(ModItems.BEACON_TALISMAN.get());
                output.accept(ModItems.MAGNET_TALISMAN.get());
                output.accept(ModItems.TIDE_TALISMAN.get());
                output.accept(ModItems.TEMPORARY_SHIELD.get());
                output.accept(ModItems.WARD_STONE.get());
                output.accept(ModItems.WARD_CRAFTER.get());
                output.accept(ModItems.MAGIC_FLOW_CONVERTER.get());
                output.accept(ModItems.MAGIC_BATTERY.get());
                output.accept(ModItems.MAGIC_RELAY.get());
                output.accept(ModItems.ARCANE_QUARRY.get());
                output.accept(ModItems.QUARRY_MARKER.get());
                output.accept(ModItems.CRYSTAL_DRIVE_BAY.get());
                output.accept(ModItems.QUANTUM_STORAGE_CORE.get());
                output.accept(ModItems.ARCANE_ACCUMULATOR.get());
                output.accept(ModItems.DARK_ACCUMULATOR.get());
                output.accept(ModItems.FIRE_ACCUMULATOR.get());
                output.accept(ModItems.WATER_ACCUMULATOR.get());
                output.accept(ModItems.EARTH_ACCUMULATOR.get());
                output.accept(ModItems.LIFE_ACCUMULATOR.get());
                output.accept(ModItems.STORM_ACCUMULATOR.get());
                output.accept(ModItems.CREATIVE_RF_GENERATOR.get());
                output.accept(ModItems.WARD_PERIMETER_STONE.get());
                output.accept(ModItems.TELEPORT_PORTAL.get());
                output.accept(ModItems.WARLOCK_SPAWN_EGG.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> COOKING = TABS.register("cooking", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ourmagic.cooking"))
            .icon(() -> new ItemStack(ModItems.HEARTY_SANDWICH.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.TOMATO_SEEDS.get());
    output.accept(ModItems.TOMATO.get());
    output.accept(ModItems.ONION_SEEDS.get());
    output.accept(ModItems.ONION.get());
    output.accept(ModItems.CABBAGE_SEEDS.get());
    output.accept(ModItems.CABBAGE.get());
    output.accept(ModItems.LETTUCE_SEEDS.get());
    output.accept(ModItems.LETTUCE.get());
    output.accept(ModItems.CORN_SEEDS.get());
    output.accept(ModItems.CORN.get());
    output.accept(ModItems.CUCUMBER_SEEDS.get());
    output.accept(ModItems.CUCUMBER.get());
    output.accept(ModItems.TRELLIS.get());
    output.accept(ModItems.APPLE_FRUIT_LEAVES.get());
    output.accept(ModItems.PEAR.get());
    output.accept(ModItems.PEAR_FRUIT_LEAVES.get());
    output.accept(ModItems.CHERRY.get());
    output.accept(ModItems.CHERRY_FRUIT_LEAVES.get());
    output.accept(ModItems.PEACH.get());
    output.accept(ModItems.PEACH_FRUIT_LEAVES.get());
    output.accept(ModItems.ORANGE.get());
    output.accept(ModItems.ORANGE_FRUIT_LEAVES.get());
    output.accept(ModItems.LEMON.get());
    output.accept(ModItems.LEMON_FRUIT_LEAVES.get());
    output.accept(ModItems.APPLE_SAPLING.get());
    output.accept(ModItems.PEAR_SAPLING.get());
    output.accept(ModItems.CHERRY_SAPLING.get());
    output.accept(ModItems.PEACH_SAPLING.get());
    output.accept(ModItems.ORANGE_SAPLING.get());
    output.accept(ModItems.LEMON_SAPLING.get());
    output.accept(ModItems.GARLIC.get());
    output.accept(ModItems.GARLIC_SEEDS.get());
    output.accept(ModItems.BASIL.get());
    output.accept(ModItems.BASIL_SEEDS.get());
    output.accept(ModItems.ROSEMARY.get());
    output.accept(ModItems.ROSEMARY_SEEDS.get());
    output.accept(ModItems.MINT.get());
    output.accept(ModItems.MINT_SEEDS.get());
    output.accept(ModItems.GINGER.get());
    output.accept(ModItems.GINGER_SEEDS.get());
    output.accept(ModItems.CHILI_PEPPER.get());
    output.accept(ModItems.CHILI_PEPPER_SEEDS.get());
    output.accept(ModItems.HERB_DRYING_RACK.get());
                output.accept(ModItems.SERVING_PLATTER.get());
                output.accept(ModItems.INGREDIENT_BASKET.get());
                output.accept(ModItems.PANTRY_CABINET.get());
                output.accept(ModItems.PANTRY_SHELF.get());
                output.accept(ModItems.COOKBOOK.get());
                output.accept(ModItems.STOVE.get());
                output.accept(ModItems.BAKING_OVEN.get());
                output.accept(ModItems.BREAD_DOUGH.get());
                output.accept(ModItems.PASTRY_DOUGH.get());
                output.accept(ModItems.APPLE_PASTRY.get());
                output.accept(ModItems.CHERRY_PASTRY.get());
                output.accept(ModItems.RUSTIC_BREAD.get());
                output.accept(ModItems.BUTTERLESS_BISCUIT.get());
                output.accept(ModItems.APPLE_PIE.get());
                output.accept(ModItems.CHERRY_PIE.get());
                output.accept(ModItems.SKILLET.get());
                output.accept(ModItems.FRIED_EGG.get());
                output.accept(ModItems.CRISPY_POTATOES.get());
                output.accept(ModItems.SEARED_STEAK.get());
                output.accept(ModItems.FRIED_FISH.get());
                output.accept(ModItems.GRILLED_CARROT.get());
                output.accept(ModItems.FRIED_MUSHROOM.get());
                output.accept(ModItems.COOKING_POT.get());
                output.accept(ModItems.VEGETABLE_SOUP.get());
                output.accept(ModItems.BEEF_STEW.get());
                output.accept(ModItems.CHICKEN_SOUP.get());
                output.accept(ModItems.FISH_STEW.get());
                output.accept(ModItems.FOREST_MUSHROOM_SOUP.get());
                output.accept(ModItems.HEARTY_MUSHROOM_STEW.get());
                output.accept(ModItems.EMBER_BROTH.get());
                output.accept(ModItems.VERDANT_STEW.get());
                output.accept(ModItems.TIDAL_CHOWDER.get());
                output.accept(ModItems.STORMFRUIT_TART.get());
                output.accept(ModItems.EARTHEN_FEAST.get());
                output.accept(ModItems.SHADOWBERRY_PASTRY.get());
                output.accept(ModItems.SHEPHERDS_PIE.get());
                output.accept(ModItems.ROASTED_VEGETABLE_MEDLEY.get());
                output.accept(ModItems.FARMERS_BREAKFAST.get());
                output.accept(ModItems.HARVEST_STEW.get());
                output.accept(ModItems.CREAMY_POTATO_SOUP.get());
                output.accept(ModItems.ROASTED_CHICKEN_STEW.get());
                output.accept(ModItems.GARLIC_BREAD.get());
                output.accept(ModItems.HERB_ROLLS.get());
                output.accept(ModItems.FRUIT_PASTRY.get());
                output.accept(ModItems.APPLE_CRUMBLE.get());
                output.accept(ModItems.CHERRY_PIE.get());
                output.accept(ModItems.PEACH_COBBLER.get());
                output.accept(ModItems.POTATO_SOUP.get());
                output.accept(ModItems.BASIL_GARDEN_SOUP.get());
                output.accept(ModItems.ROSEMARY_BEEF_STEW.get());
                output.accept(ModItems.MINT_FOREST_SOUP.get());
                output.accept(ModItems.CHILI_FISH_STEW.get());
                output.accept(ModItems.GARLIC_CHICKEN_SOUP.get());
                output.accept(ModItems.GINGER_VEGETABLE_BROTH.get());
                output.accept(ModItems.CUTTING_BOARD.get());
                output.accept(ModItems.KITCHEN_KNIFE.get());
                output.accept(ModItems.APPLE_SLICES.get());
                output.accept(ModItems.CARROT_SLICES.get());
                output.accept(ModItems.BREAD_SLICES.get());
                output.accept(ModItems.POTATO_SLICES.get());
                output.accept(ModItems.BEETROOT_SLICES.get());
                output.accept(ModItems.CARROT_SALAD.get());
                output.accept(ModItems.BERRY_MIX.get());
                output.accept(ModItems.HEARTY_SANDWICH.get());
                output.accept(ModItems.CHICKEN_SANDWICH.get());
                output.accept(ModItems.FISH_SANDWICH.get());
                output.accept(ModItems.HONEY_TOAST.get());
                output.accept(ModItems.POTATO_HASH.get());
                output.accept(ModItems.ROASTED_VEGETABLES.get());
                output.accept(ModItems.BERRY_PASTRY.get());
                output.accept(ModItems.PUMPKIN_BREAD.get());
                output.accept(ModItems.TRAIL_MIX.get());
            }).build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
