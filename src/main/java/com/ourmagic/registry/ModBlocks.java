package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import com.ourmagic.block.CreativeRfGeneratorBlock;
import com.ourmagic.block.ArcaneQuarryBlock;
import com.ourmagic.block.CrystalDriveBayBlock;
import com.ourmagic.block.MagicAccumulatorBlock;
import com.ourmagic.block.MagicBatteryBlock;
import com.ourmagic.block.MagicFlowConverterBlock;
import com.ourmagic.block.MagicRelayBlock;
import com.ourmagic.block.QuarryMarkerBlock;
import com.ourmagic.block.QuantumStorageCoreBlock;
import com.ourmagic.block.TeleportPortalBlock;
import com.ourmagic.block.TemporaryShieldBlock;
import com.ourmagic.block.WardBoundaryBlock;
import com.ourmagic.block.WardBlock;
import com.ourmagic.block.WardCamouflageBlock;
import com.ourmagic.block.WardCrafterBlock;
import com.ourmagic.block.WardPerimeterStoneBlock;
import com.ourmagic.block.WardStoneBlock;
import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, OurMagic.MOD_ID);

    public static final RegistryObject<Block> MAGICAL_CHEST = BLOCKS.register("magical_chest", () -> new com.ourmagic.block.MagicalChestBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN).strength(5.0F, 1200.0F).lightLevel(state -> 6).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> TEMPORARY_SHIELD = BLOCKS.register("temporary_shield",
            () -> new TemporaryShieldBlock(BlockBehaviour.Properties.copy(Blocks.LIGHT_BLUE_STAINED_GLASS)
                    .strength(-1.0F, 3600000.0F)
                    .noOcclusion()
                    .lightLevel(state -> 4)));
    public static final RegistryObject<Block> WARD_STONE = BLOCKS.register("ward_stone",
            () -> new WardStoneBlock(BlockBehaviour.Properties.copy(Blocks.CRYING_OBSIDIAN)
                    .strength(5.0F, 1200.0F)
                    // The visible Ward Stone is rendered entirely by its block-entity renderer.
                    // Do not let the logical full block cull the terrain faces beneath/around it;
                    // otherwise a camouflage-hidden multiblock can leave black missing-face tiles.
                    .noOcclusion()
                    .lightLevel(state -> 6)));
    public static final RegistryObject<Block> WARD_CRAFTER = BLOCKS.register("ward_crafter",
            () -> new WardCrafterBlock(BlockBehaviour.Properties.copy(Blocks.ENCHANTING_TABLE)
                    .strength(4.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> MAGIC_FLOW_CONVERTER = BLOCKS.register("magic_flow_converter",
            () -> new MagicFlowConverterBlock(BlockBehaviour.Properties.copy(Blocks.LODESTONE)
                    .strength(4.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 5)));
    public static final RegistryObject<Block> MAGIC_BATTERY = BLOCKS.register("magic_battery",
            () -> new MagicBatteryBlock(BlockBehaviour.Properties.copy(Blocks.RESPAWN_ANCHOR)
                    .strength(8.0F, 1200.0F)
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> MAGIC_RELAY = BLOCKS.register("magic_relay",
            () -> new MagicRelayBlock(BlockBehaviour.Properties.copy(Blocks.LODESTONE)
                    .strength(4.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 6)));
    public static final RegistryObject<Block> ARCANE_QUARRY = BLOCKS.register("arcane_quarry",
            () -> new ArcaneQuarryBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILES)
                    .strength(5.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 6)));
    public static final RegistryObject<Block> QUARRY_MARKER = BLOCKS.register("quarry_marker",
            () -> new QuarryMarkerBlock(BlockBehaviour.Properties.copy(Blocks.LODESTONE)
                    .strength(2.5F, 9.0F)
                    .noOcclusion()
                    .lightLevel(state -> 5)));
    public static final RegistryObject<Block> CRYSTAL_DRIVE_BAY = BLOCKS.register("crystal_drive_bay",
            () -> new CrystalDriveBayBlock(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN)
                    .strength(4.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 5)));
    public static final RegistryObject<Block> QUANTUM_STORAGE_CORE = BLOCKS.register("quantum_storage_core",
            () -> new QuantumStorageCoreBlock(BlockBehaviour.Properties.copy(Blocks.RESPAWN_ANCHOR)
                    .strength(6.0F, 30.0F)
                    .noOcclusion()
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> ARCANE_ACCUMULATOR = BLOCKS.register("arcane_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.ARCANE, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 8)));
    public static final RegistryObject<Block> DARK_ACCUMULATOR = BLOCKS.register("dark_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.DARK, BlockBehaviour.Properties.copy(Blocks.SCULK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 4)));
    public static final RegistryObject<Block> FIRE_ACCUMULATOR = BLOCKS.register("fire_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.FIRE, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 9)));
    public static final RegistryObject<Block> WATER_ACCUMULATOR = BLOCKS.register("water_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.WATER, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> EARTH_ACCUMULATOR = BLOCKS.register("earth_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.EARTH, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 5)));
    public static final RegistryObject<Block> LIFE_ACCUMULATOR = BLOCKS.register("life_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.LIFE, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> STORM_ACCUMULATOR = BLOCKS.register("storm_accumulator",
            () -> new MagicAccumulatorBlock(MagicEnergyType.STORM, BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .strength(3.0F, 9.0F)
                    .lightLevel(state -> 10)));
    public static final RegistryObject<Block> CREATIVE_RF_GENERATOR = BLOCKS.register("creative_rf_generator",
            () -> new CreativeRfGeneratorBlock(BlockBehaviour.Properties.copy(Blocks.REDSTONE_BLOCK)
                    .strength(4.0F, 18.0F)
                    .noOcclusion()
                    .lightLevel(state -> 12)));
    public static final RegistryObject<Block> WARD_PERIMETER_STONE = BLOCKS.register("ward_perimeter_stone",
            () -> new WardPerimeterStoneBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS)
                    .strength(3.5F, 12.0F)
                    .lightLevel(state -> 2)));
    public static final RegistryObject<Block> TELEPORT_PORTAL = BLOCKS.register("teleport_portal",
            () -> new TeleportPortalBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILES)
                    .strength(3.5F, 12.0F)
                    .noOcclusion()
                    .lightLevel(state -> 7)));
    public static final RegistryObject<Block> WARD_BOUNDARY = BLOCKS.register("ward_boundary",
            () -> new WardBoundaryBlock(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .strength(-1.0F, 3600000.0F)
                    .forceSolidOn()
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, entityType) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .noLootTable()));
    public static final RegistryObject<Block> WARD_CAMOUFLAGE = BLOCKS.register("ward_camouflage",
            () -> new WardCamouflageBlock(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .strength(-1.0F, 3600000.0F)
                    .forceSolidOn()
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, entityType) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .noLootTable()));
    public static final RegistryObject<Block> WARD = BLOCKS.register("ward",
            () -> new WardBlock(BlockBehaviour.Properties.copy(Blocks.AIR)
                    .air()
                    .noCollission()
                    .noOcclusion()
                    .replaceable()
                    .lightLevel(state -> state.getValue(WardBlock.LEVEL))
                    .isValidSpawn((state, level, pos, entityType) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .noLootTable()));

    public static final RegistryObject<Block> ARCANE_BOOKSHELF = BLOCKS.register("arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.BOOKSHELF).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> SPRUCE_ARCANE_BOOKSHELF = BLOCKS.register("spruce_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.SPRUCE_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> BIRCH_ARCANE_BOOKSHELF = BLOCKS.register("birch_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.BIRCH_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> JUNGLE_ARCANE_BOOKSHELF = BLOCKS.register("jungle_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> ACACIA_ARCANE_BOOKSHELF = BLOCKS.register("acacia_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.ACACIA_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> DARK_OAK_ARCANE_BOOKSHELF = BLOCKS.register("dark_oak_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.DARK_OAK_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> MANGROVE_ARCANE_BOOKSHELF = BLOCKS.register("mangrove_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.MANGROVE_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> CHERRY_ARCANE_BOOKSHELF = BLOCKS.register("cherry_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> BAMBOO_ARCANE_BOOKSHELF = BLOCKS.register("bamboo_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.BAMBOO_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> CRIMSON_ARCANE_BOOKSHELF = BLOCKS.register("crimson_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.CRIMSON_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> WARPED_ARCANE_BOOKSHELF = BLOCKS.register("warped_arcane_bookshelf", () -> new com.ourmagic.block.ArcaneBookshelfBlock(BlockBehaviour.Properties.copy(Blocks.WARPED_PLANKS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> CUTTING_BOARD = BLOCKS.register("cutting_board", () -> new com.ourmagic.block.CuttingBoardBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).strength(0.8F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> BAKING_OVEN = BLOCKS.register("baking_oven", () -> new com.ourmagic.block.BakingOvenBlock(BlockBehaviour.Properties.copy(Blocks.BRICKS).lightLevel(s -> s.getValue(com.ourmagic.block.BakingOvenBlock.LIT) ? 13 : 0).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> ENCHANTED_OVEN = BLOCKS.register("enchanted_oven", () -> new com.ourmagic.block.BakingOvenBlock(BlockBehaviour.Properties.copy(Blocks.BRICKS).lightLevel(s -> s.getValue(com.ourmagic.block.BakingOvenBlock.LIT) ? 13 : 0).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> SMOKEHOUSE = BLOCKS.register("smokehouse", () -> new com.ourmagic.block.SmokehouseBlock(BlockBehaviour.Properties.copy(Blocks.SMOKER).lightLevel(s -> s.getValue(com.ourmagic.block.SmokehouseBlock.LIT) ? 10 : 0).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> SALT_DEPOSIT = BLOCKS.register("salt_deposit", () -> new net.minecraft.world.level.block.FallingBlock(BlockBehaviour.Properties.copy(Blocks.SAND)));
    public static final RegistryObject<Block> SALT_BASIN = BLOCKS.register("salt_basin", () -> new com.ourmagic.block.SaltBasinBlock(BlockBehaviour.Properties.copy(Blocks.BRICKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> GRAIN_MILL = BLOCKS.register("grain_mill", () -> new com.ourmagic.block.CulinaryProcessorBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), com.ourmagic.recipe.CulinaryProcessingRecipe.Station.MILL));
    public static final RegistryObject<Block> MORTAR_AND_PESTLE = BLOCKS.register("mortar_and_pestle", () -> new com.ourmagic.block.CulinaryProcessorBlock(BlockBehaviour.Properties.copy(Blocks.STONE).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), com.ourmagic.recipe.CulinaryProcessingRecipe.Station.MORTAR));
    public static final RegistryObject<Block> MIXING_BOWL = BLOCKS.register("mixing_bowl", () -> new com.ourmagic.block.CulinaryProcessorBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), com.ourmagic.recipe.CulinaryProcessingRecipe.Station.MIXER));
    public static final RegistryObject<Block> ARCANE_MIXING_BOWL = BLOCKS.register("arcane_mixing_bowl", () -> new com.ourmagic.block.CulinaryProcessorBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), com.ourmagic.recipe.CulinaryProcessingRecipe.Station.MIXER));
    public static final RegistryObject<Block> AGING_CROCK = BLOCKS.register("aging_crock", () -> new com.ourmagic.block.CulinaryProcessorBlock(BlockBehaviour.Properties.copy(Blocks.TERRACOTTA).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), com.ourmagic.recipe.CulinaryProcessingRecipe.Station.CROCK));
    public static final RegistryObject<Block> PREPARATION_COUNTER = BLOCKS.register("preparation_counter", () -> new com.ourmagic.block.PreparationCounterBlock(BlockBehaviour.Properties.copy(Blocks.CRAFTING_TABLE)));
    public static final RegistryObject<Block> STOVE = BLOCKS.register("stove", () -> new com.ourmagic.block.StoveBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE).lightLevel(state -> state.getValue(com.ourmagic.block.StoveBlock.LIT) ? 13 : 0).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> RUNIC_STOVE = BLOCKS.register("runic_stove", () -> new com.ourmagic.block.StoveBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE).lightLevel(state -> state.getValue(com.ourmagic.block.StoveBlock.LIT) ? 13 : 0).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> COOKING_POT = BLOCKS.register("cooking_pot", () -> new com.ourmagic.block.CookingPotBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(2F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> SELF_STIRRING_POT = BLOCKS.register("self_stirring_pot", () -> new com.ourmagic.block.CookingPotBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(2F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    public static final RegistryObject<Block> SKILLET = BLOCKS.register("skillet", () -> new com.ourmagic.block.SkilletBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(2F).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Block> TOMATO_CROP = BLOCKS.register("tomato_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.TOMATO_SEEDS.get(), () -> ModItems.TOMATO.get()));
    public static final RegistryObject<Block> ONION_CROP = BLOCKS.register("onion_crop", () -> new com.ourmagic.block.VegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.ONION_SEEDS.get()));
    public static final RegistryObject<Block> CABBAGE_CROP = BLOCKS.register("cabbage_crop", () -> new com.ourmagic.block.VegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.CABBAGE_SEEDS.get()));
    public static final RegistryObject<Block> LETTUCE_CROP = BLOCKS.register("lettuce_crop", () -> new com.ourmagic.block.VegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.LETTUCE_SEEDS.get()));
    public static final RegistryObject<Block> CORN_CROP = BLOCKS.register("corn_crop", () -> new com.ourmagic.block.CornCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.CORN_SEEDS.get()));
    public static final RegistryObject<Block> CUCUMBER_CROP = BLOCKS.register("cucumber_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.CUCUMBER_SEEDS.get(), () -> ModItems.CUCUMBER.get()));
    public static final RegistryObject<Block> WILD_TOMATO = BLOCKS.register("wild_tomato", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_ONION = BLOCKS.register("wild_onion", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_CABBAGE = BLOCKS.register("wild_cabbage", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_LETTUCE = BLOCKS.register("wild_lettuce", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_CORN = BLOCKS.register("wild_corn", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_CUCUMBER = BLOCKS.register("wild_cucumber", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> CORN_TOP = BLOCKS.register("corn_top", () -> new com.ourmagic.block.CornTopBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT).noLootTable()));
    public static final RegistryObject<Block> TRELLIS = BLOCKS.register("trellis", () -> new com.ourmagic.block.TrellisBlock(BlockBehaviour.Properties.copy(Blocks.OAK_FENCE).noOcclusion()));
    public static final RegistryObject<Block> APPLE_FRUIT_LEAVES = BLOCKS.register("apple_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES), () -> net.minecraft.world.item.Items.APPLE));
    public static final RegistryObject<Block> PEAR_FRUIT_LEAVES = BLOCKS.register("pear_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.BIRCH_LEAVES), () -> ModItems.PEAR.get()));
    public static final RegistryObject<Block> CHERRY_FRUIT_LEAVES = BLOCKS.register("cherry_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_LEAVES), () -> ModItems.CHERRY.get()));
    public static final RegistryObject<Block> PEACH_FRUIT_LEAVES = BLOCKS.register("peach_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES), () -> ModItems.PEACH.get()));
    public static final RegistryObject<Block> ORANGE_FRUIT_LEAVES = BLOCKS.register("orange_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_LEAVES), () -> ModItems.ORANGE.get()));
    public static final RegistryObject<Block> LEMON_FRUIT_LEAVES = BLOCKS.register("lemon_fruit_leaves", () -> new com.ourmagic.block.FruitLeavesBlock(BlockBehaviour.Properties.copy(Blocks.JUNGLE_LEAVES), () -> ModItems.LEMON.get()));
    public static final RegistryObject<Block> HANGING_APPLE = BLOCKS.register("hanging_apple", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> net.minecraft.world.item.Items.APPLE));
    public static final RegistryObject<Block> HANGING_PEAR = BLOCKS.register("hanging_pear", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> ModItems.PEAR.get()));
    public static final RegistryObject<Block> HANGING_CHERRY = BLOCKS.register("hanging_cherry", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> ModItems.CHERRY.get()));
    public static final RegistryObject<Block> HANGING_PEACH = BLOCKS.register("hanging_peach", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> ModItems.PEACH.get()));
    public static final RegistryObject<Block> HANGING_ORANGE = BLOCKS.register("hanging_orange", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> ModItems.ORANGE.get()));
    public static final RegistryObject<Block> HANGING_LEMON = BLOCKS.register("hanging_lemon", () -> new com.ourmagic.block.HangingFruitBlock(BlockBehaviour.Properties.copy(Blocks.COCOA).noCollission().noOcclusion().randomTicks(), () -> ModItems.LEMON.get()));
    public static final RegistryObject<Block> APPLE_SAPLING = BLOCKS.register("apple_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES, () -> HANGING_APPLE.get(), 4, 2));
    public static final RegistryObject<Block> PEAR_SAPLING = BLOCKS.register("pear_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.BIRCH_LOG, () -> Blocks.BIRCH_LEAVES, () -> HANGING_PEAR.get(), 5, 2));
    public static final RegistryObject<Block> CHERRY_SAPLING = BLOCKS.register("cherry_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.CHERRY_LOG, () -> Blocks.CHERRY_LEAVES, () -> HANGING_CHERRY.get(), 4, 3));
    public static final RegistryObject<Block> PEACH_SAPLING = BLOCKS.register("peach_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES, () -> HANGING_PEACH.get(), 4, 2));
    public static final RegistryObject<Block> ORANGE_SAPLING = BLOCKS.register("orange_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.JUNGLE_LOG, () -> Blocks.JUNGLE_LEAVES, () -> HANGING_ORANGE.get(), 3, 2));
    public static final RegistryObject<Block> LEMON_SAPLING = BLOCKS.register("lemon_sapling", () -> new com.ourmagic.block.OrchardSaplingBlock(BlockBehaviour.Properties.copy(Blocks.OAK_SAPLING), () -> Blocks.JUNGLE_LOG, () -> Blocks.JUNGLE_LEAVES, () -> HANGING_LEMON.get(), 3, 1));
    public static final RegistryObject<Block> GARLIC_CROP = BLOCKS.register("garlic_crop", () -> new com.ourmagic.block.VegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.GARLIC_SEEDS.get()));
    public static final RegistryObject<Block> BASIL_CROP = BLOCKS.register("basil_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.BASIL_SEEDS.get(), () -> ModItems.BASIL.get()));
    public static final RegistryObject<Block> ROSEMARY_CROP = BLOCKS.register("rosemary_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.ROSEMARY_SEEDS.get(), () -> ModItems.ROSEMARY.get()));
    public static final RegistryObject<Block> MINT_CROP = BLOCKS.register("mint_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.MINT_SEEDS.get(), () -> ModItems.MINT.get()));
    public static final RegistryObject<Block> GINGER_CROP = BLOCKS.register("ginger_crop", () -> new com.ourmagic.block.VegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.GINGER_SEEDS.get()));
    public static final RegistryObject<Block> CHILI_PEPPER_CROP = BLOCKS.register("chili_pepper_crop", () -> new com.ourmagic.block.RegrowingVegetableCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT), () -> ModItems.CHILI_PEPPER_SEEDS.get(), () -> ModItems.CHILI_PEPPER.get()));
    public static final RegistryObject<Block> WILD_GARLIC = BLOCKS.register("wild_garlic", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_BASIL = BLOCKS.register("wild_basil", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_ROSEMARY = BLOCKS.register("wild_rosemary", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_MINT = BLOCKS.register("wild_mint", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_GINGER = BLOCKS.register("wild_ginger", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> WILD_CHILI_PEPPER = BLOCKS.register("wild_chili_pepper", () -> new com.ourmagic.block.WildVegetableBlock(BlockBehaviour.Properties.copy(Blocks.GRASS).noCollission().noOcclusion().instabreak()));
    public static final RegistryObject<Block> HERB_DRYING_RACK = BLOCKS.register("herb_drying_rack", () -> new com.ourmagic.block.HerbDryingRackBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion()));
    public static final RegistryObject<Block> KNIFE_RACK = BLOCKS.register("knife_rack", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true));
    public static final RegistryObject<Block> SPICE_RACK = BLOCKS.register("spice_rack", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true));
    public static final RegistryObject<Block> UTENSIL_HOLDER = BLOCKS.register("utensil_holder", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true));
    public static final RegistryObject<Block> HANGING_PANS = BLOCKS.register("hanging_pans", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true));
    public static final RegistryObject<Block> FLOUR_SACK = BLOCKS.register("flour_sack", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), false));
    public static final RegistryObject<Block> INGREDIENT_BARREL = BLOCKS.register("ingredient_barrel", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), false));
    public static final RegistryObject<Block> OAK_KITCHEN_COUNTER = BLOCKS.register("oak_kitchen_counter", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), false));
    public static final RegistryObject<Block> SPRUCE_KITCHEN_COUNTER = BLOCKS.register("spruce_kitchen_counter", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), false));
    public static final RegistryObject<Block> KITCHEN_BASIN = BLOCKS.register("kitchen_basin", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), false));
    public static final RegistryObject<Block> FEAST_PLATTER = BLOCKS.register("feast_platter", () -> new com.ourmagic.block.FoodDisplayBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), true));
    public static final RegistryObject<Block> SERVING_PLATTER = BLOCKS.register("serving_platter", () -> new com.ourmagic.block.FoodDisplayBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion(), true));
    public static final RegistryObject<Block> EVERWARM_PLATTER = BLOCKS.register("everwarm_platter", () -> new com.ourmagic.block.FoodDisplayBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion(), true));
    public static final RegistryObject<Block> INGREDIENT_BASKET = BLOCKS.register("ingredient_basket", () -> new com.ourmagic.block.FoodDisplayBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion(), false));
    public static final RegistryObject<Block> PANTRY_CABINET = BLOCKS.register("pantry_cabinet", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.BARREL), false));
    public static final RegistryObject<Block> FROSTSTONE_PANTRY = BLOCKS.register("froststone_pantry", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.BARREL), false));
    public static final RegistryObject<Block> PANTRY_SHELF = BLOCKS.register("pantry_shelf", () -> new com.ourmagic.block.PantryStorageBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).noOcclusion(), true));
    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
