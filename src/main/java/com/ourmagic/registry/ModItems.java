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
    public static final RegistryObject<Item> ASURAN_INSPECTION_SHARD=ITEMS.register("asuran_inspection_shard",()->new com.ourmagic.runic.AsuranInspectionShard(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASURAN_DICTIONARY=ITEMS.register("asuran_dictionary",()->new com.ourmagic.runic.AsuranDictionaryItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASURAN_MANUSCRIPT=ITEMS.register("asuran_manuscript",()->new com.ourmagic.runic.AsuranManuscriptItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire", () -> new GrimoireItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GUIDE_BOOK = ITEMS.register("guide_book", () -> new GuideBookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GUIDE_BOOK_2 = ITEMS.register("guide_book_2", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 1));
    public static final RegistryObject<Item> GUIDE_BOOK_3 = ITEMS.register("guide_book_3", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 2));
    public static final RegistryObject<Item> GUIDE_BOOK_4 = ITEMS.register("guide_book_4", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 3));
    public static final RegistryObject<Item> GUIDE_BOOK_5 = ITEMS.register("guide_book_5", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 4));
    public static final RegistryObject<Item> GUIDE_BOOK_6 = ITEMS.register("guide_book_6", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 5));
    public static final RegistryObject<Item> GUIDE_BOOK_7 = ITEMS.register("guide_book_7", () -> new GuideBookItem(new Item.Properties().stacksTo(1), 6));
    public static final RegistryObject<Item> RUNIC_COMPONENT_CATALOG = ITEMS.register("runic_component_catalog", () -> new com.ourmagic.item.RunicComponentCatalogItem(new Item.Properties().stacksTo(1)));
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

    public static final RegistryObject<Item> RUNE_FORGE_CORE = ITEMS.register("rune_forge_core", () -> new BlockItem(ModBlocks.RUNE_FORGE_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_CRUCIBLE = ITEMS.register("arcane_crucible", () -> new BlockItem(ModBlocks.ARCANE_CRUCIBLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_CASTING_BASIN = ITEMS.register("runic_casting_basin", () -> new BlockItem(ModBlocks.RUNIC_CASTING_BASIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_ASSEMBLY_ALTAR = ITEMS.register("runic_assembly_altar", () -> new BlockItem(ModBlocks.RUNIC_ASSEMBLY_ALTAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASURA_PEDESTAL=ITEMS.register("asura_pedestal",()->new BlockItem(ModBlocks.ASURA_PEDESTAL.get(),new Item.Properties()));
    public static final RegistryObject<Item> ASURA_PYLON=ITEMS.register("asura_pylon",()->new BlockItem(ModBlocks.ASURA_PYLON.get(),new Item.Properties()));
    public static final RegistryObject<Item> ASURA_RITUAL_FLOOR=ITEMS.register("asura_ritual_floor",()->new BlockItem(ModBlocks.ASURA_RITUAL_FLOOR.get(),new Item.Properties()));
    public static final RegistryObject<Item> RUNE_ENGRAVER = ITEMS.register("rune_engraver", () -> new BlockItem(ModBlocks.RUNE_ENGRAVER.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_STABILIZER = ITEMS.register("runic_stabilizer", () -> new BlockItem(ModBlocks.RUNIC_STABILIZER.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_FORGE_BRICKS = ITEMS.register("runic_forge_bricks", () -> new BlockItem(ModBlocks.RUNIC_FORGE_BRICKS.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNIC_GLASS = ITEMS.register("runic_glass", () -> new BlockItem(ModBlocks.RUNIC_GLASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARCANE_HEATING_CORE = ITEMS.register("arcane_heating_core", () -> new BlockItem(ModBlocks.ARCANE_HEATING_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CRUCIBLE_DRAIN = ITEMS.register("crucible_drain", () -> new BlockItem(ModBlocks.CRUCIBLE_DRAIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_FAUCET = ITEMS.register("runic_faucet", () -> new BlockItem(ModBlocks.RUNIC_FAUCET.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_CASTING_TABLE = ITEMS.register("runic_casting_table", () -> new BlockItem(ModBlocks.RUNIC_CASTING_TABLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MOLTEN_RESERVOIR = ITEMS.register("molten_reservoir", () -> new BlockItem(ModBlocks.MOLTEN_RESERVOIR.get(), new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_CONDUIT = ITEMS.register("runic_conduit", () -> new BlockItem(ModBlocks.RUNIC_CONDUIT.get(), new Item.Properties()));

    public static final RegistryObject<Item> RUNIC_COMPONENT=ITEMS.register("runic_component",()->new com.ourmagic.runic.RunicComponentItem(new Item.Properties()));
    public static final java.util.Map<com.ourmagic.runic.RunicPart,RegistryObject<Item>> RUNIC_MOLDS=new java.util.EnumMap<>(com.ourmagic.runic.RunicPart.class);
    static {
        for(var part:com.ourmagic.runic.RunicPart.values())
            RUNIC_MOLDS.put(part,ITEMS.register(part.id+"_mold",()->new Item(new Item.Properties().stacksTo(1))));
    }
    public static final java.util.Map<com.ourmagic.runic.MoltenMetals,RegistryObject<Item>> ALLOY_INGOTS=new java.util.EnumMap<>(com.ourmagic.runic.MoltenMetals.class);
    public static final java.util.Map<com.ourmagic.runic.MoltenMetals,RegistryObject<Item>> ALLOY_BLOCKS=new java.util.EnumMap<>(com.ourmagic.runic.MoltenMetals.class);
    static {
        for(var m:com.ourmagic.runic.MoltenMetals.values()){
            if(m.ordinal()<3)continue;
            String id=m.id.substring(7);
            ALLOY_INGOTS.put(m,ITEMS.register(id+"_ingot",()->new Item(new Item.Properties())));
            ALLOY_BLOCKS.put(m,ITEMS.register(id+"_billet",()->new Item(new Item.Properties())));
        }
    }
    public static final java.util.Map<com.ourmagic.runic.RunicAssembly,RegistryObject<Item>> RUNIC_EQUIPMENT=new java.util.EnumMap<>(com.ourmagic.runic.RunicAssembly.class);
    static {
        for(var kind:com.ourmagic.runic.RunicAssembly.values()) RUNIC_EQUIPMENT.put(kind,ITEMS.register("runic_"+kind.id,()->switch(kind){
            case SWORD,PICKAXE,AXE,SHOVEL,HOE,DAGGER,GREATSWORD,WARHAMMER,SPEAR -> new com.ourmagic.runic.RunicCombatItem(kind,new Item.Properties());
            case BOW -> new com.ourmagic.runic.RunicBowItem(new Item.Properties().durability(384));
            case ARROW -> new com.ourmagic.runic.RunicArrowItem(new Item.Properties().stacksTo(64));
            case SHIELD -> new com.ourmagic.runic.RunicShieldItem(new Item.Properties());
            case HELMET,CHESTPLATE,LEGGINGS,BOOTS -> new com.ourmagic.runic.RunicArmorItem(kind,net.minecraft.world.item.ArmorItem.Type.valueOf(kind.name()),new Item.Properties());
            default -> new com.ourmagic.runic.RunicEquipmentItem(kind,new Item.Properties().stacksTo(1));
        }));
    }
    public static final RegistryObject<Item> RUNIC_LOOM=ITEMS.register("runic_loom",()->new BlockItem(ModBlocks.RUNIC_LOOM.get(),new Item.Properties()));
    public static final RegistryObject<Item> RUNIC_FABRIC=ITEMS.register("runic_fabric",()->new com.ourmagic.runic.RunicFabricItem(new Item.Properties()));
    public static final java.util.Map<String,RegistryObject<Item>> RAW_HIDES=new java.util.LinkedHashMap<>();
    static {for(String id:new String[]{"polar_bear_fur","wolf_hide","goat_hide","hoglin_hide","strider_hide"})RAW_HIDES.put(id,ITEMS.register(id,()->new Item(new Item.Properties())));}
    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
