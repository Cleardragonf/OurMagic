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

    public static final RegistryObject<Block> RUNE_FORGE_CORE = BLOCKS.register("rune_forge_core",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 10)));
    public static final RegistryObject<Block> ARCANE_CRUCIBLE = BLOCKS.register("arcane_crucible",
            () -> new com.ourmagic.runic.ArcaneCrucibleBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 7)));
    public static final RegistryObject<Block> RUNIC_CASTING_BASIN = BLOCKS.register("runic_casting_basin",
            () -> new com.ourmagic.runic.RunicCastingBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 3)));
    public static final RegistryObject<Block> RUNIC_ASSEMBLY_ALTAR = BLOCKS.register("runic_assembly_altar",
            () -> new com.ourmagic.runic.RunicAssemblyBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 4)));
    public static final RegistryObject<Block> ASURA_PEDESTAL=BLOCKS.register("asura_pedestal",()->new com.ourmagic.runic.AsuraStationBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4f).lightLevel(x->5),false));
    public static final RegistryObject<Block> ASURA_PYLON=BLOCKS.register("asura_pylon",()->new com.ourmagic.runic.AsuraStationBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4f).lightLevel(x->8),true));
    public static final RegistryObject<Block> ASURA_RITUAL_FLOOR=BLOCKS.register("asura_ritual_floor",()->new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_TILES).strength(3f)));
    public static final RegistryObject<Block> RUNE_ENGRAVER = BLOCKS.register("rune_engraver",
            () -> new com.ourmagic.runic.RuneEngraverBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 8)));
    public static final RegistryObject<Block> RUNIC_STABILIZER = BLOCKS.register("runic_stabilizer",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 9)));
    public static final RegistryObject<Block> RUNIC_FORGE_BRICKS = BLOCKS.register("runic_forge_bricks",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));

    public static final RegistryObject<Block> RUNIC_GLASS = BLOCKS.register("runic_glass", () -> new net.minecraft.world.level.block.GlassBlock(BlockBehaviour.Properties.copy(Blocks.GLASS).noOcclusion().lightLevel(state -> 0)));
    public static final RegistryObject<Block> ARCANE_HEATING_CORE = BLOCKS.register("arcane_heating_core", () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 10)));
    public static final RegistryObject<Block> CRUCIBLE_DRAIN = BLOCKS.register("crucible_drain", () -> new com.ourmagic.runic.MoltenTransportBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));
    public static final RegistryObject<Block> RUNIC_FAUCET = BLOCKS.register("runic_faucet", () -> new com.ourmagic.runic.MoltenTransportBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));
    public static final RegistryObject<Block> RUNIC_CASTING_TABLE = BLOCKS.register("runic_casting_table", () -> new com.ourmagic.runic.RunicCastingBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));
    public static final RegistryObject<Block> MOLTEN_RESERVOIR = BLOCKS.register("molten_reservoir", () -> new com.ourmagic.runic.MoltenTransportBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));
    public static final RegistryObject<Block> RUNIC_CONDUIT = BLOCKS.register("runic_conduit", () -> new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS).strength(4.0F, 12.0F).requiresCorrectToolForDrops().lightLevel(state -> 0)));

    public static final RegistryObject<Block> RUNIC_LOOM=BLOCKS.register("runic_loom",()->new com.ourmagic.runic.RunicLoomBlock(BlockBehaviour.Properties.copy(Blocks.LOOM).strength(2.5f).lightLevel(s->5)));
    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
