package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.client.particle.MagicSpriteParticle;
import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModEntities;
import com.ourmagic.registry.ModMenus;
import com.ourmagic.registry.ModParticles;
import com.ourmagic.registry.ModItems;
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
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.RUNIC_COMPONENT.get(),new net.minecraft.resources.ResourceLocation("ourmagic","part"),(stack,level,entity,seed)->{
                var part=stack.hasTag()?com.ourmagic.runic.RunicPart.read(stack.getTag().getString("Part")):null;
                return part==null?0f:part.ordinal()+1f;
            });
            var bow=ModItems.RUNIC_EQUIPMENT.get(com.ourmagic.runic.RunicAssembly.BOW).get();
            net.minecraft.client.renderer.item.ItemProperties.register(bow,new net.minecraft.resources.ResourceLocation("pulling"),(stack,level,entity,seed)->entity!=null&&entity.isUsingItem()&&entity.getUseItem()==stack?1f:0f);
            net.minecraft.client.renderer.item.ItemProperties.register(bow,new net.minecraft.resources.ResourceLocation("pull"),(stack,level,entity,seed)->entity!=null&&entity.isUsingItem()&&entity.getUseItem()==stack?(stack.getUseDuration()-entity.getUseItemRemainingTicks())/(float)com.ourmagic.runic.RunicRangedStats.bow(stack).drawTicks():0f);
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.RUNIC_EQUIPMENT.get(com.ourmagic.runic.RunicAssembly.SHIELD).get(),
                new net.minecraft.resources.ResourceLocation("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0f : 0.0f);
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.RUNIC_EQUIPMENT.get(com.ourmagic.runic.RunicAssembly.ARROW).get(),
                new net.minecraft.resources.ResourceLocation("ourmagic","head"),(stack,level,entity,seed)->{
                    for(var piece:com.ourmagic.runic.RunicAssembly.ARROW.pieces(stack))if(piece.slot().equals("head"))
                        return switch(piece.part()){case BROADHEAD->1;case BODKIN->2;case BLUNT->3;case BARBED->4;case CRESCENT->5;case RUNIC_ARROWHEAD->6;default->0;};
                    return 0;
                });
            MenuScreens.register(ModMenus.RUNE_ENGRAVER.get(), RuneEngraverScreen::new);
            MenuScreens.register(ModMenus.RUNIC_ASSEMBLY.get(), RunicAssemblyScreen::new);
            MenuScreens.register(ModMenus.ARCANE_CRUCIBLE.get(), ArcaneCrucibleScreen::new);
            MenuScreens.register(ModMenus.WAND.get(), WandScreen::new);
            MenuScreens.register(ModMenus.SPELLCRAFT.get(), SpellcraftScreen::new);
            MenuScreens.register(ModMenus.WARD_CRAFTER.get(), WardCrafterScreen::new);
            MenuScreens.register(ModMenus.PLAYER_UPGRADES.get(), PlayerUpgradeScreen::new);
            MenuScreens.register(ModMenus.CRYSTAL_DRIVE_BAY.get(), CrystalDriveBayScreen::new);
            MenuScreens.register(ModMenus.ARCANE_QUARRY.get(), ArcaneQuarryScreen::new);
            MenuScreens.register(ModMenus.QUANTUM_STORAGE.get(), QuantumStorageScreen::new);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.TEMPORARY_SHIELD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WARD_BOUNDARY.get(), RenderType.translucent());
            BlockEntityRenderers.register(ModBlockEntities.ASURA_STATION.get(), AsuraPedestalRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.ARCANE_CRUCIBLE.get(), ArcaneCrucibleRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.RUNIC_CASTING.get(), RunicCastingRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.RUNIC_ASSEMBLY.get(), RunicAssemblyRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.RUNE_ENGRAVER.get(), RuneEngraverRenderer::new);
            BlockEntityRenderers.register(ModBlockEntities.MOLTEN_TRANSPORT.get(), MoltenFaucetRenderer::new);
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
        event.register(StaffColors::color, ModItems.STAFF.get());
        event.register(RunicItemColors::component, ModItems.RUNIC_COMPONENT.get());
        event.register(RunicItemColors::fabric, ModItems.RUNIC_FABRIC.get());
        for (var entry : ModItems.RUNIC_EQUIPMENT.entrySet()) {
            var kind = entry.getKey();
            event.register((stack, tint) -> RunicItemColors.equipment(kind, stack, tint), entry.getValue().get());
        }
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
        event.registerEntityRenderer(ModEntities.RUNIC_ARROW.get(), RunicArrowRenderer::new);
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
