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
                output.accept(ModItems.RUNE_FORGE_CORE.get());
                output.accept(ModItems.RUNIC_GLASS.get());
                output.accept(ModItems.ARCANE_HEATING_CORE.get());
                output.accept(ModItems.CRUCIBLE_DRAIN.get());
                output.accept(ModItems.RUNIC_FAUCET.get());
                output.accept(ModItems.RUNIC_CASTING_TABLE.get());
                for(var entry:ModItems.ALLOY_INGOTS.values())output.accept(entry.get());
                for(var entry:ModItems.ALLOY_BLOCKS.values())output.accept(entry.get());
                for(var part:com.ourmagic.runic.RunicPart.values()) output.accept(ModItems.RUNIC_MOLDS.get(part).get());
                for(var part:com.ourmagic.runic.RunicPart.values()){
                    for(var metal:com.ourmagic.runic.MoltenMetals.values()) output.accept(part.create(metal));
                }
                output.accept(ModItems.MOLTEN_RESERVOIR.get());
                output.accept(ModItems.RUNIC_CONDUIT.get());
                output.accept(ModItems.ARCANE_CRUCIBLE.get());
                output.accept(ModItems.RUNIC_CASTING_BASIN.get());
                output.accept(ModItems.RUNIC_ASSEMBLY_ALTAR.get());
                output.accept(ModItems.RUNIC_LOOM.get());
                for(var hide:ModItems.RAW_HIDES.values())output.accept(hide.get());
                for(var fabric:com.ourmagic.runic.RunicSoftMaterial.values())output.accept(fabric.create());
                output.accept(ModItems.RUNE_ENGRAVER.get());
                output.accept(ModItems.ASURA_PEDESTAL.get());
                output.accept(ModItems.ASURA_PYLON.get());
                output.accept(ModItems.ASURA_RITUAL_FLOOR.get());
                output.accept(ModItems.RUNIC_STABILIZER.get());
                output.accept(ModItems.RUNIC_FORGE_BRICKS.get());
                output.accept(ModItems.GRIMOIRE.get());
                output.accept(ModItems.ASURAN_MANUSCRIPT.get());
                output.accept(ModItems.ASURAN_DICTIONARY.get());
                output.accept(ModItems.ASURAN_INSPECTION_SHARD.get());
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
                output.accept(ModItems.GUIDE_BOOK_7.get());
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

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
