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
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.TEMPORARY_SHIELD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WARD_BOUNDARY.get(), RenderType.translucent());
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
    public static void registerGuardianLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RunicSentinelModel.LAYER, RunicSentinelModel::createLayer);
        event.registerLayerDefinition(SpellwardenModel.LAYER, SpellwardenModel::createLayer);
        event.registerLayerDefinition(ArcaneRangerModel.LAYER, ArcaneRangerModel::createLayer);
        event.registerLayerDefinition(RunicGolemModel.LAYER, RunicGolemModel::createLayer);
        event.registerLayerDefinition(CorruptedGolemModel.LAYER, CorruptedGolemModel::createLayer);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CORRUPTED_THRALL.get(), net.minecraft.client.renderer.entity.VindicatorRenderer::new);
        event.registerEntityRenderer(ModEntities.CORRUPTED_RANGER.get(), net.minecraft.client.renderer.entity.PillagerRenderer::new);
        event.registerEntityRenderer(ModEntities.CORRUPTED_ARCANIST.get(), net.minecraft.client.renderer.entity.EvokerRenderer::new);
        event.registerEntityRenderer(ModEntities.CORRUPTED_GOLEM.get(), context ->
                new net.minecraft.client.renderer.entity.MobRenderer<com.ourmagic.entity.CorruptedGolemEntity, CorruptedGolemModel>(
                        context, new CorruptedGolemModel(context.bakeLayer(CorruptedGolemModel.LAYER)), 0.8F) {
                    { addLayer(new GuardianGlowLayer<>(this, "corrupted_golem")); }
                    @Override public net.minecraft.resources.ResourceLocation getTextureLocation(com.ourmagic.entity.CorruptedGolemEntity entity) {
                        return new net.minecraft.resources.ResourceLocation("ourmagic", "textures/entity/corrupted_golem.png");
                    }
                });

        event.registerEntityRenderer(ModEntities.WARLOCK.get(), WarlockRenderer::new);
        event.registerEntityRenderer(ModEntities.RUNIC_SENTINEL.get(), RunicSentinelRenderer::new);
        event.registerEntityRenderer(ModEntities.RUNIC_GOLEM.get(), context ->
                new net.minecraft.client.renderer.entity.MobRenderer<com.ourmagic.entity.RunicGolemEntity, RunicGolemModel>(
                        context, new RunicGolemModel(context.bakeLayer(RunicGolemModel.LAYER)), 0.8F) {
                    { addLayer(new GuardianGlowLayer<>(this, "runic_golem")); }
                    @Override public net.minecraft.resources.ResourceLocation getTextureLocation(com.ourmagic.entity.RunicGolemEntity entity) {
                        return new net.minecraft.resources.ResourceLocation("ourmagic", "textures/entity/runic_golem.png");
                    }
                });
        event.registerEntityRenderer(ModEntities.ARCANE_RANGER.get(), context ->
                new net.minecraft.client.renderer.entity.HumanoidMobRenderer<com.ourmagic.entity.ArcaneRangerEntity, ArcaneRangerModel>(
                        context, new ArcaneRangerModel(context.bakeLayer(ArcaneRangerModel.LAYER)), 0.5F) {
                    { addLayer(new GuardianGlowLayer<>(this, "arcane_ranger")); }
                    @Override public net.minecraft.resources.ResourceLocation getTextureLocation(com.ourmagic.entity.ArcaneRangerEntity entity) {
                        return new net.minecraft.resources.ResourceLocation("ourmagic", "textures/entity/arcane_ranger.png");
                    }
                });
        event.registerEntityRenderer(ModEntities.SPELLWARDEN.get(), context ->
                new net.minecraft.client.renderer.entity.HumanoidMobRenderer<com.ourmagic.entity.SpellwardenEntity, SpellwardenModel>(
                        context, new SpellwardenModel(context.bakeLayer(SpellwardenModel.LAYER)), 0.5F) {
                    { addLayer(new GuardianGlowLayer<>(this, "spellwarden")); }
                    @Override public net.minecraft.resources.ResourceLocation getTextureLocation(com.ourmagic.entity.SpellwardenEntity entity) {
                        return new net.minecraft.resources.ResourceLocation("ourmagic", "textures/entity/spellwarden.png");
                    }
                });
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
