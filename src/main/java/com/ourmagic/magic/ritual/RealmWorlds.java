package com.ourmagic.magic.ritual;

import com.ourmagic.OurMagic;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.dimension.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.item.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import java.util.*;

/** Runtime level stems are persisted in level.dat; the portal is not the world's power supply. */
public final class RealmWorlds {
    private RealmWorlds(){}
    public record Profile(String biome,String terrain,String environment,String features,List<String> extraBiomes){}
    public static Profile profile(ItemStack biome,ItemStack terrain,ItemStack environment,ItemStack features,ItemStack extraOne,ItemStack extraTwo){
        String b=biome(biome),t=terrain(terrain),e=environment(environment),f=features(features);
        if(b==null||t==null||e==null||f==null)return null;
        if(t.equals("flat")&&f.equals("mixed"))return null;
        if(!t.equals("flat")&&(f.equals("villages")||f.equals("barren")||f.equals("lakes")))return null;
        List<String> extra=new ArrayList<>();
        for(ItemStack item:List.of(extraOne,extraTwo)){
            if(item.isEmpty())continue;
            String value=biome(item);
            if(value==null)return null;
            if(!value.equals(b)&&!extra.contains(value))extra.add(value);
        }
        if(t.equals("flat")&&!extra.isEmpty())return null;
        return new Profile(b,t,e,f,List.copyOf(extra));
    }
    private static String biome(ItemStack stack){
        if(stack.isEmpty())return "plains";
        if(stack.is(Items.GRASS_BLOCK))return "plains";
        if(stack.is(Items.SAND))return "desert";
        if(stack.is(Items.SNOW_BLOCK))return "snowy_plains";
        if(stack.is(Items.JUNGLE_SAPLING))return "jungle";
        if(stack.is(Items.MYCELIUM))return "mushroom_fields";
        if(stack.is(Items.OAK_SAPLING))return "forest";
        if(stack.is(Items.BLUE_ICE))return "ice_spikes";
        if(stack.is(Items.ACACIA_SAPLING))return "savanna";
        if(stack.is(Items.CHERRY_SAPLING))return "cherry_grove";
        if(stack.is(Items.CACTUS))return "badlands";
        if(stack.is(Items.SPRUCE_SAPLING))return "taiga";
        if(stack.is(Items.DARK_OAK_SAPLING))return "dark_forest";
        if(stack.is(Items.BIRCH_SAPLING))return "birch_forest";
        if(stack.is(Items.MANGROVE_PROPAGULE))return "mangrove_swamp";
        if(stack.is(Items.LILY_PAD))return "swamp";
        if(stack.is(Items.BAMBOO))return "bamboo_jungle";
        if(stack.is(Items.SUNFLOWER))return "sunflower_plains";
        if(stack.is(Items.POPPY))return "flower_forest";
        if(stack.is(Items.PACKED_ICE))return "frozen_ocean";
        if(stack.is(Items.KELP))return "ocean";
        if(stack.is(Items.TROPICAL_FISH))return "warm_ocean";
        if(stack.is(Items.PRISMARINE))return "deep_ocean";
        if(stack.is(Items.RED_SAND))return "eroded_badlands";
        if(stack.is(Items.GOAT_HORN))return "meadow";
        if(stack.is(Items.MOSS_BLOCK))return "lush_caves";
        if(stack.is(Items.DRIPSTONE_BLOCK))return "dripstone_caves";
        if(stack.is(Items.SCULK))return "deep_dark";
        if(stack.is(Items.NETHERRACK))return "nether_wastes";
        if(stack.is(Items.CRIMSON_FUNGUS))return "crimson_forest";
        if(stack.is(Items.WARPED_FUNGUS))return "warped_forest";
        if(stack.is(Items.SOUL_SAND))return "soul_sand_valley";
        if(stack.is(Items.BASALT))return "basalt_deltas";
        if(stack.is(Items.END_STONE))return "end_highlands";
        return null;
    }
    private static String terrain(ItemStack stack){
        if(stack.isEmpty())return "overworld";
        if(stack.is(Items.STONE))return "overworld";
        if(stack.is(Items.DIRT))return "overworld";
        if(stack.is(Items.DEEPSLATE))return "amplified";
        if(stack.is(Items.FEATHER))return "end";
        if(stack.is(Items.OBSIDIAN))return "nether";
        if(stack.is(Items.SMOOTH_STONE))return "flat";
        return null;
    }
    private static String environment(ItemStack stack){
        if(stack.isEmpty())return "normal";
        if(stack.is(Items.CLOCK))return "normal";
        if(stack.is(Items.SUNFLOWER))return "day";
        if(stack.is(Items.GLOWSTONE_DUST))return "bright";
        if(stack.is(Items.COAL))return "night";
        if(stack.is(Items.SOUL_TORCH))return "dark";
        return null;
    }
    private static String features(ItemStack stack){
        if(stack.isEmpty())return "natural";
        if(stack.is(Items.COMPASS))return "mixed";
        if(stack.is(Items.EMERALD))return "villages";
        if(stack.is(Items.GLASS))return "barren";
        if(stack.is(Items.WATER_BUCKET))return "lakes";
        if(stack.is(Items.BONE_MEAL))return "natural";
        return null;
    }
    public static boolean isCreated(ResourceKey<Level> key){
        return key.location().getNamespace().equals(OurMagic.MOD_ID)&&key.location().getPath().startsWith("realm/");
    }
    public static ResourceKey<Level> address(ItemStack stack){
        if(!stack.is(Items.PAPER)||!stack.hasTag())return null;
        ResourceLocation id=ResourceLocation.tryParse(stack.getTag().getString("OurMagicRealm"));
        if(id==null)return null;
        ResourceKey<Level> key=ResourceKey.create(Registries.DIMENSION,id);
        return isCreated(key)?key:null;
    }
    public static ItemStack paper(ResourceKey<Level> key,Profile profile){
        ItemStack stack=new ItemStack(Items.PAPER);
        CompoundTag tag=stack.getOrCreateTag();
        tag.putString("OurMagicRealm",key.location().toString());
        tag.putString("RealmBiome",profile.biome());tag.putString("RealmTerrain",profile.terrain());
        tag.putString("RealmEnvironment",profile.environment());tag.putString("RealmFeatures",profile.features());
        tag.putString("RealmExtraBiomes",String.join(", ",profile.extraBiomes()));
        stack.setHoverName(Component.literal("Realm Address: "+key.location().getPath().substring(6)));
        net.minecraft.nbt.ListTag lore=new net.minecraft.nbt.ListTag();
        for(String line:List.of("Address: "+key.location(),"Biome: "+profile.biome(),"Terrain: "+profile.terrain(),"Environment: "+profile.environment(),"Features: "+profile.features(),"Extra biomes: "+(profile.extraBiomes().isEmpty()?"None":String.join(", ",profile.extraBiomes())),"Reusable gateway offering"))
            lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal(line))));
        stack.getOrCreateTagElement("display").put("Lore",lore);
        return stack;
    }
    @SuppressWarnings("deprecation")
    public static ServerLevel create(MinecraftServer server,Profile profile){
        ResourceLocation id=new ResourceLocation(OurMagic.MOD_ID,"realm/"+UUID.randomUUID().toString());
        ResourceKey<Level> key=ResourceKey.create(Registries.DIMENSION,id);
        var access=server.registryAccess();
        var biome=access.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME,new ResourceLocation("minecraft",profile.biome())));
        var typeKey=profile.environment().equals("normal")?BuiltinDimensionTypes.OVERWORLD:
                ResourceKey.create(Registries.DIMENSION_TYPE,new ResourceLocation(OurMagic.MOD_ID,"realm_"+profile.environment()));
        var type=access.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(typeKey);
        net.minecraft.world.level.chunk.ChunkGenerator generator;
        if(profile.terrain().equals("flat")){
            var structures=access.registryOrThrow(Registries.STRUCTURE_SET);
            java.util.List<Holder<net.minecraft.world.level.levelgen.structure.StructureSet>> allowed=new ArrayList<>();
            if(profile.features().equals("villages"))
                allowed.add(structures.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,new ResourceLocation("minecraft","villages"))));
            var flat=new net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings(
                    Optional.of(HolderSet.direct(allowed)),biome,List.of());
            flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1,net.minecraft.world.level.block.Blocks.BEDROCK));
            flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(60,net.minecraft.world.level.block.Blocks.STONE));
            flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(3,net.minecraft.world.level.block.Blocks.DIRT));
            flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1,net.minecraft.world.level.block.Blocks.GRASS_BLOCK));
            if(profile.features().equals("natural")||profile.features().equals("villages"))flat.setDecoration();
            if(profile.features().equals("lakes")){
                var placed=access.registryOrThrow(Registries.PLACED_FEATURE);
                flat=new net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings(Optional.of(HolderSet.direct(allowed)),biome,
                    List.of(placed.getHolderOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,new ResourceLocation("minecraft","lake_lava_underground"))),
                            placed.getHolderOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,new ResourceLocation("minecraft","lake_lava_surface")))));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1,net.minecraft.world.level.block.Blocks.BEDROCK));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(63,net.minecraft.world.level.block.Blocks.STONE));
                flat.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1,net.minecraft.world.level.block.Blocks.GRASS_BLOCK));
                flat.setAddLakes();
            }
            flat.updateLayers();
            generator=new net.minecraft.world.level.levelgen.FlatLevelSource(flat);
        }else{
            var settings=access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,new ResourceLocation("minecraft",profile.terrain())));
            BiomeSource source=new FixedBiomeSource(biome);
            if(profile.features().equals("mixed")||!profile.extraBiomes().isEmpty()){
                var pool=new ArrayList<Holder<Biome>>();
                pool.add(biome);
                for(String name:profile.extraBiomes().isEmpty()?List.of("plains","forest","desert","taiga","windswept_hills","ocean"):profile.extraBiomes()){
                    var holder=access.registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME,new ResourceLocation("minecraft",name)));
                    holder.ifPresent(h->{if(!pool.contains(h))pool.add(h);});
                }
                source=new CheckerboardColumnBiomeSource(HolderSet.direct(pool),4);
            }
            generator=new NoiseBasedChunkGenerator(source,settings);
        }
        var stem=new LevelStem(type,generator);
        // Replace the frozen stem registry so vanilla saves the generator with the world.
        var old=access.registryOrThrow(Registries.LEVEL_STEM);
        var replacement=new MappedRegistry<LevelStem>(Registries.LEVEL_STEM,old.registryLifecycle(),false);
        for(var entry:old.entrySet())replacement.register(entry.getKey(),entry.getValue(),old.lifecycle(entry.getValue()));
        Registry.register(replacement,ResourceKey.create(Registries.LEVEL_STEM,id),stem);
        replacement.freeze();
        var worldData=server.getWorldData();
        ServerLevel level=new ServerLevel(server,server.executor,server.storageSource,
                new DerivedLevelData(worldData,worldData.overworldData()),key,stem,
                server.progressListenerFactory.create(11),false,
                BiomeManager.obfuscateSeed(worldData.worldGenOptions().seed()),List.of(),false,null);
        var composite=(RegistryAccess.ImmutableRegistryAccess)server.registries().compositeAccess();
        var registries=new HashMap<ResourceKey<? extends Registry<?>>,Registry<?>>(composite.registries);
        registries.put(Registries.LEVEL_STEM,replacement);
        composite.registries=registries;
        server.forgeGetWorldMap().put(key,level);
        server.overworld().getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
        server.markWorldsDirty();
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
        com.ourmagic.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(),
                new com.ourmagic.network.RealmDimensionPacket(id));
        return level;
    }
}
