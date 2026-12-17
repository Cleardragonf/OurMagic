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

    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.AsuraStationEntity>> ASURA_STATION=BLOCK_ENTITIES.register("asura_station",()->BlockEntityType.Builder.of(com.ourmagic.runic.AsuraStationEntity::new,ModBlocks.ASURA_PEDESTAL.get(),ModBlocks.ASURA_PYLON.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.ArcaneCrucibleEntity>> ARCANE_CRUCIBLE = BLOCK_ENTITIES.register("arcane_crucible",
            () -> BlockEntityType.Builder.of(com.ourmagic.runic.ArcaneCrucibleEntity::new, ModBlocks.ARCANE_CRUCIBLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.MoltenTransportEntity>> MOLTEN_TRANSPORT = BLOCK_ENTITIES.register("molten_transport",
            () -> BlockEntityType.Builder.of(com.ourmagic.runic.MoltenTransportEntity::new, ModBlocks.CRUCIBLE_DRAIN.get(), ModBlocks.RUNIC_FAUCET.get(), ModBlocks.MOLTEN_RESERVOIR.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.RunicCastingEntity>> RUNIC_CASTING=BLOCK_ENTITIES.register("runic_casting",()->BlockEntityType.Builder.of(com.ourmagic.runic.RunicCastingEntity::new,ModBlocks.RUNIC_CASTING_TABLE.get(),ModBlocks.RUNIC_CASTING_BASIN.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.RunicAssemblyEntity>> RUNIC_ASSEMBLY=BLOCK_ENTITIES.register("runic_assembly",()->BlockEntityType.Builder.of(com.ourmagic.runic.RunicAssemblyEntity::new,ModBlocks.RUNIC_ASSEMBLY_ALTAR.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.ourmagic.runic.RuneEngraverEntity>> RUNE_ENGRAVER=BLOCK_ENTITIES.register("rune_engraver",()->BlockEntityType.Builder.of(com.ourmagic.runic.RuneEngraverEntity::new,ModBlocks.RUNE_ENGRAVER.get()).build(null));
    private ModBlockEntities() {
    }

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
