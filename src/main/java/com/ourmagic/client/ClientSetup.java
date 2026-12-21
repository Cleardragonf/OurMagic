package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.client.particle.MagicSpriteParticle;
import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModEntities;
import com.ourmagic.registry.ModMenus;
import com.ourmagic.registry.ModParticles;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.WAND.get(), WandScreen::new);
            MenuScreens.register(ModMenus.SPELLCRAFT.get(), SpellcraftScreen::new);
            MenuScreens.register(ModMenus.WARD_CRAFTER.get(), WardCrafterScreen::new);
            MenuScreens.register(ModMenus.PLAYER_UPGRADES.get(), PlayerUpgradeScreen::new);
            MenuScreens.register(ModMenus.CRYSTAL_DRIVE_BAY.get(), CrystalDriveBayScreen::new);
            MenuScreens.register(ModMenus.ARCANE_QUARRY.get(), ArcaneQuarryScreen::new);
            MenuScreens.register(ModMenus.QUANTUM_STORAGE.get(), QuantumStorageScreen::new);
            MenuScreens.register(ModMenus.PREPARATION_COUNTER.get(), PreparationCounterScreen::new);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.TEMPORARY_SHIELD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WARD_BOUNDARY.get(), RenderType.translucent());
            BlockEntityRenderers.register(ModBlockEntities.BAKING_OVEN.get(), c->new BatchKitchenRenderer<com.ourmagic.block.entity.BakingOvenEntity>(c,e->e.batch));
            BlockEntityRenderers.register(ModBlockEntities.SMOKEHOUSE.get(), c->new BatchKitchenRenderer<com.ourmagic.block.entity.SmokehouseEntity>(c,e->e.batch));
            BlockEntityRenderers.register(ModBlockEntities.CULINARY_PROCESSOR.get(), CulinaryProcessorRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.COOKING_POT.get(), CookingPotRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.SKILLET.get(), SkilletRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.CUTTING_BOARD.get(), CuttingBoardRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.HERB_DRYING_RACK.get(), HerbDryingRackRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.FOOD_DISPLAY.get(), FoodDisplayRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.PANTRY_STORAGE.get(), PantryStorageRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.ARCANE_BOOKSHELF.get(), ArcaneBookshelfRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.MAGIC_BATTERY.get(), MagicBatteryBlockEntityRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.WARD_STONE.get(), WardStoneBlockEntityRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.MAGIC_RELAY.get(), MagicRelayBlockEntityRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.CREATIVE_RF_GENERATOR.get(), CreativeRfGeneratorBlockEntityRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.TELEPORT_PORTAL.get(), TeleportPortalBlockEntityRenderer::new);
        });
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(StaffColors::color, com.ourmagic.registry.ModItems.STAFF.get());
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? BiomeColors.getAverageWaterColor(level, pos)
                : 0x3F76E4, ModBlocks.WARD_BOUNDARY.get());
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WARLOCK.get(), WarlockRenderer::new);
    }
    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.ARCANE_SPARK.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.ARCANE));
        event.registerSpriteSet(ModParticles.RUNE_GLYPH.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.RUNE));
        event.registerSpriteSet(ModParticles.FIRE_EMBER.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.FIRE));
        event.registerSpriteSet(ModParticles.WATER_GLINT.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.WATER));
        event.registerSpriteSet(ModParticles.WIND_WISP.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.WIND));
        event.registerSpriteSet(ModParticles.EARTH_MOTE.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.EARTH));
        event.registerSpriteSet(ModParticles.STORM_ARC.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.STORM));
        event.registerSpriteSet(ModParticles.LIFE_BLOOM.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.LIFE));
        event.registerSpriteSet(ModParticles.HOLY_MOTE.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.HOLY));
        event.registerSpriteSet(ModParticles.DARK_WISP.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.DARK));
        event.registerSpriteSet(ModParticles.FROST_SHARD.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.FROST));
        event.registerSpriteSet(ModParticles.BLOOD_DROP.get(), sprites -> new MagicSpriteParticle.Provider(sprites, MagicSpriteParticle.Preset.BLOOD));
    }
}

