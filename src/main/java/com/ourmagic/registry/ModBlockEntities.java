package com.ourmagic.registry;

import com.ourmagic.OurMagic;
import com.ourmagic.block.entity.CreativeRfGeneratorBlockEntity;
import com.ourmagic.block.entity.ArcaneQuarryBlockEntity;
import com.ourmagic.block.entity.CrystalDriveBayBlockEntity;
import com.ourmagic.block.entity.MagicAccumulatorBlockEntity;
import com.ourmagic.block.entity.MagicBatteryBlockEntity;
import com.ourmagic.block.entity.MagicFlowConverterBlockEntity;
import com.ourmagic.block.entity.MagicRelayBlockEntity;
import com.ourmagic.block.entity.QuarryMarkerBlockEntity;
import com.ourmagic.block.entity.TeleportPortalBlockEntity;
import com.ourmagic.block.entity.WardCamouflageBlockEntity;
import com.ourmagic.block.entity.WardStoneBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, OurMagic.MOD_ID);

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.MagicalChestBlockEntity>> MAGICAL_CHEST = BLOCK_ENTITIES.register("magical_chest",
            () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.MagicalChestBlockEntity::new, ModBlocks.MAGICAL_CHEST.get()).build(null));
    public static final RegistryObject<BlockEntityType<WardStoneBlockEntity>> WARD_STONE = BLOCK_ENTITIES.register("ward_stone",
            () -> BlockEntityType.Builder.of(WardStoneBlockEntity::new, ModBlocks.WARD_STONE.get()).build(null));
    public static final RegistryObject<BlockEntityType<MagicFlowConverterBlockEntity>> MAGIC_FLOW_CONVERTER = BLOCK_ENTITIES.register("magic_flow_converter",
            () -> BlockEntityType.Builder.of(MagicFlowConverterBlockEntity::new, ModBlocks.MAGIC_FLOW_CONVERTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<MagicBatteryBlockEntity>> MAGIC_BATTERY = BLOCK_ENTITIES.register("magic_battery",
            () -> BlockEntityType.Builder.of(MagicBatteryBlockEntity::new, ModBlocks.MAGIC_BATTERY.get()).build(null));
    public static final RegistryObject<BlockEntityType<MagicRelayBlockEntity>> MAGIC_RELAY = BLOCK_ENTITIES.register("magic_relay",
            () -> BlockEntityType.Builder.of(MagicRelayBlockEntity::new, ModBlocks.MAGIC_RELAY.get()).build(null));
    public static final RegistryObject<BlockEntityType<ArcaneQuarryBlockEntity>> ARCANE_QUARRY = BLOCK_ENTITIES.register("arcane_quarry",
            () -> BlockEntityType.Builder.of(ArcaneQuarryBlockEntity::new, ModBlocks.ARCANE_QUARRY.get()).build(null));
    public static final RegistryObject<BlockEntityType<QuarryMarkerBlockEntity>> QUARRY_MARKER = BLOCK_ENTITIES.register("quarry_marker",
            () -> BlockEntityType.Builder.of(QuarryMarkerBlockEntity::new, ModBlocks.QUARRY_MARKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CrystalDriveBayBlockEntity>> CRYSTAL_DRIVE_BAY = BLOCK_ENTITIES.register("crystal_drive_bay",
            () -> BlockEntityType.Builder.of(CrystalDriveBayBlockEntity::new, ModBlocks.CRYSTAL_DRIVE_BAY.get()).build(null));
    public static final RegistryObject<BlockEntityType<MagicAccumulatorBlockEntity>> MAGIC_ACCUMULATOR = BLOCK_ENTITIES.register("magic_accumulator",
            () -> BlockEntityType.Builder.of(MagicAccumulatorBlockEntity::new,
                    ModBlocks.ARCANE_ACCUMULATOR.get(),
                    ModBlocks.DARK_ACCUMULATOR.get(),
                    ModBlocks.FIRE_ACCUMULATOR.get(),
                    ModBlocks.WATER_ACCUMULATOR.get(),
                    ModBlocks.EARTH_ACCUMULATOR.get(),
                    ModBlocks.LIFE_ACCUMULATOR.get(),
                    ModBlocks.STORM_ACCUMULATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<CreativeRfGeneratorBlockEntity>> CREATIVE_RF_GENERATOR = BLOCK_ENTITIES.register("creative_rf_generator",
            () -> BlockEntityType.Builder.of(CreativeRfGeneratorBlockEntity::new, ModBlocks.CREATIVE_RF_GENERATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<TeleportPortalBlockEntity>> TELEPORT_PORTAL = BLOCK_ENTITIES.register("teleport_portal",
            () -> BlockEntityType.Builder.of(TeleportPortalBlockEntity::new, ModBlocks.TELEPORT_PORTAL.get()).build(null));
    public static final RegistryObject<BlockEntityType<WardCamouflageBlockEntity>> WARD_CAMOUFLAGE = BLOCK_ENTITIES.register("ward_camouflage",
            () -> BlockEntityType.Builder.of(WardCamouflageBlockEntity::new, ModBlocks.WARD_CAMOUFLAGE.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.ArcaneBookshelfEntity>> ARCANE_BOOKSHELF = BLOCK_ENTITIES.register("arcane_bookshelf", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.ArcaneBookshelfEntity::new, ModBlocks.ARCANE_BOOKSHELF.get(), ModBlocks.SPRUCE_ARCANE_BOOKSHELF.get(), ModBlocks.BIRCH_ARCANE_BOOKSHELF.get(), ModBlocks.JUNGLE_ARCANE_BOOKSHELF.get(), ModBlocks.ACACIA_ARCANE_BOOKSHELF.get(), ModBlocks.DARK_OAK_ARCANE_BOOKSHELF.get(), ModBlocks.MANGROVE_ARCANE_BOOKSHELF.get(), ModBlocks.CHERRY_ARCANE_BOOKSHELF.get(), ModBlocks.BAMBOO_ARCANE_BOOKSHELF.get(), ModBlocks.CRIMSON_ARCANE_BOOKSHELF.get(), ModBlocks.WARPED_ARCANE_BOOKSHELF.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.CuttingBoardEntity>> CUTTING_BOARD = BLOCK_ENTITIES.register("cutting_board", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.CuttingBoardEntity::new, ModBlocks.CUTTING_BOARD.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.BakingOvenEntity>> BAKING_OVEN = BLOCK_ENTITIES.register("baking_oven", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.BakingOvenEntity::new, ModBlocks.BAKING_OVEN.get(), ModBlocks.ENCHANTED_OVEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.SmokehouseEntity>> SMOKEHOUSE = BLOCK_ENTITIES.register("smokehouse", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.SmokehouseEntity::new, ModBlocks.SMOKEHOUSE.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.SaltBasinEntity>> SALT_BASIN = BLOCK_ENTITIES.register("salt_basin", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.SaltBasinEntity::new, ModBlocks.SALT_BASIN.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.StoveEntity>> STOVE = BLOCK_ENTITIES.register("stove", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.StoveEntity::new, ModBlocks.STOVE.get(), ModBlocks.RUNIC_STOVE.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.CookingPotEntity>> COOKING_POT = BLOCK_ENTITIES.register("cooking_pot", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.CookingPotEntity::new, ModBlocks.COOKING_POT.get(), ModBlocks.SELF_STIRRING_POT.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.SkilletEntity>> SKILLET = BLOCK_ENTITIES.register("skillet", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.SkilletEntity::new, ModBlocks.SKILLET.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.HerbDryingRackEntity>> HERB_DRYING_RACK = BLOCK_ENTITIES.register("herb_drying_rack", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.HerbDryingRackEntity::new, ModBlocks.HERB_DRYING_RACK.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.FoodDisplayEntity>> FOOD_DISPLAY = BLOCK_ENTITIES.register("food_display", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.FoodDisplayEntity::new, ModBlocks.SERVING_PLATTER.get(), ModBlocks.EVERWARM_PLATTER.get(), ModBlocks.INGREDIENT_BASKET.get(), ModBlocks.FEAST_PLATTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.PantryStorageEntity>> PANTRY_STORAGE = BLOCK_ENTITIES.register("pantry_storage", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.PantryStorageEntity::new, ModBlocks.PANTRY_CABINET.get(), ModBlocks.FROSTSTONE_PANTRY.get(), ModBlocks.PANTRY_SHELF.get(), ModBlocks.KNIFE_RACK.get(), ModBlocks.SPICE_RACK.get(), ModBlocks.UTENSIL_HOLDER.get(), ModBlocks.HANGING_PANS.get(), ModBlocks.FLOUR_SACK.get(), ModBlocks.INGREDIENT_BARREL.get(), ModBlocks.OAK_KITCHEN_COUNTER.get(), ModBlocks.SPRUCE_KITCHEN_COUNTER.get(), ModBlocks.KITCHEN_BASIN.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.CulinaryProcessorEntity>> CULINARY_PROCESSOR = BLOCK_ENTITIES.register("culinary_processor", () -> BlockEntityType.Builder.of(com.ourmagic.block.entity.CulinaryProcessorEntity::new, ModBlocks.GRAIN_MILL.get(), ModBlocks.MORTAR_AND_PESTLE.get(), ModBlocks.MIXING_BOWL.get(), ModBlocks.ARCANE_MIXING_BOWL.get(), ModBlocks.AGING_CROCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.block.entity.PreparationCounterEntity>> PREPARATION_COUNTER =
            BLOCK_ENTITIES.register("preparation_counter", () -> BlockEntityType.Builder.of(
                    com.ourmagic.block.entity.PreparationCounterEntity::new, ModBlocks.PREPARATION_COUNTER.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
