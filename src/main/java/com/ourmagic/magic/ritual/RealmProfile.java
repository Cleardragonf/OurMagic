package com.ourmagic.magic.ritual;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** Immutable, validated realm properties. Each offering position has a separate vocabulary. */
public record RealmProfile(String biome,String terrain,String material,String time,String fluid,String life) {
    private static final Map<String,String> BIOME=Map.ofEntries(Map.entry("oak_sapling","forest"),Map.entry("jungle_sapling","jungle"),Map.entry("bamboo","bamboo_jungle"),Map.entry("acacia_sapling","savanna"),Map.entry("spruce_sapling","taiga"),Map.entry("birch_sapling","birch_forest"),Map.entry("dark_oak_sapling","dark_forest"),Map.entry("cherry_sapling","cherry_grove"),Map.entry("mangrove_propagule","mangrove_swamp"),Map.entry("cactus","desert"),Map.entry("red_sand","badlands"),Map.entry("snow_block","snowy_plains"),Map.entry("ice","ice_spikes"),Map.entry("packed_ice","frozen_peaks"),Map.entry("lily_pad","swamp"),Map.entry("mycelium","mushroom_fields"),Map.entry("seagrass","ocean"),Map.entry("kelp","deep_ocean"),Map.entry("tube_coral","warm_ocean"),Map.entry("blue_ice","frozen_ocean"),Map.entry("moss_block","lush_caves"),Map.entry("dripstone_block","dripstone_caves"),Map.entry("sculk","deep_dark"),Map.entry("grass_block","plains"),Map.entry("sunflower","sunflower_plains"),Map.entry("dandelion","flower_forest"),Map.entry("azalea","meadow"),Map.entry("stone","stony_peaks"),Map.entry("sweet_berries","old_growth_pine_taiga"),Map.entry("fern","old_growth_spruce_taiga"),Map.entry("sandstone","beach"),Map.entry("gravel","windswept_gravelly_hills"),Map.entry("goat_horn","jagged_peaks"),Map.entry("snowball","snowy_taiga"));
    private static final Map<String,String> TERRAIN=Map.ofEntries(Map.entry("grass_block","overworld"),Map.entry("stone","overworld"),Map.entry("deepslate","amplified"),Map.entry("dirt","flat"),Map.entry("feather","floating_islands"),Map.entry("dripstone_block","caves"));
    private static final Map<String,String> MATERIAL=Map.ofEntries(Map.entry("stone","stone"),Map.entry("deepslate","deepslate"),Map.entry("tuff","tuff"),Map.entry("calcite","calcite"),Map.entry("granite","granite"),Map.entry("diorite","diorite"),Map.entry("andesite","andesite"),Map.entry("sandstone","sandstone"),Map.entry("red_sandstone","red_sandstone"),Map.entry("netherrack","netherrack"),Map.entry("basalt","basalt"),Map.entry("blackstone","blackstone"),Map.entry("end_stone","end_stone"),Map.entry("terracotta","terracotta"),Map.entry("clay","clay"),Map.entry("prismarine","prismarine"),Map.entry("obsidian","obsidian"));
    private static final Map<String,String> TIME=Map.ofEntries(Map.entry("clock","overworld"),Map.entry("sunflower","realm_bright"),Map.entry("glowstone_dust","realm_bright"),Map.entry("ink_sac","realm_night"),Map.entry("redstone_torch","realm_twilight"),Map.entry("torch","realm_dawn"));
    private static final Map<String,String> FLUID=Map.ofEntries(Map.entry("water_bucket","water"),Map.entry("lava_bucket","lava"),Map.entry("bucket","air"));
    private static final Map<String,String> LIFE=Map.ofEntries(Map.entry("bone_meal","normal"),Map.entry("wither_rose","no_initial_mobs"));
    public static final RealmProfile DEFAULT=new RealmProfile("flower_forest","overworld","natural","overworld","water","normal");
    private static String read(OfferingSlot slot,Map<String,String> map,String fallback,int number){
        if(slot.isEmpty())return fallback;
        ItemStack stack=slot.item();
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        String value=id!=null&&id.getNamespace().equals("minecraft")?map.get(id.getPath()):null;
        if(value==null||slot.count()!=1||stack.hasTag())throw new IllegalArgumentException("Invalid realm modifier in position "+number+"; use one plain compatible item.");
        return value;
    }
    public static RealmProfile fromOfferings(List<OfferingSlot> slots){
        return new RealmProfile(read(slots.get(1),BIOME,DEFAULT.biome,2),read(slots.get(2),TERRAIN,DEFAULT.terrain,3),
            read(slots.get(3),MATERIAL,DEFAULT.material,4),read(slots.get(5),TIME,DEFAULT.time,6),
            read(slots.get(6),FLUID,DEFAULT.fluid,7),read(slots.get(7),LIFE,DEFAULT.life,8));
    }
    public CompoundTag save(){
        CompoundTag tag=new CompoundTag();
        tag.putString("Biome",biome);tag.putString("Terrain",terrain);tag.putString("Material",material);
        tag.putString("Time",time);tag.putString("Fluid",fluid);tag.putString("Life",life);return tag;
    }
    private static String stored(CompoundTag tag,String key,Map<String,String> options,String fallback){
        String value=tag.getString(key);return options.containsValue(value)||fallback.equals(value)?value:fallback;
    }
    public static RealmProfile load(CompoundTag tag){
        return new RealmProfile(stored(tag,"Biome",BIOME,DEFAULT.biome),stored(tag,"Terrain",TERRAIN,DEFAULT.terrain),
            stored(tag,"Material",MATERIAL,DEFAULT.material),stored(tag,"Time",TIME,DEFAULT.time),
            stored(tag,"Fluid",FLUID,DEFAULT.fluid),stored(tag,"Life",LIFE,DEFAULT.life));
    }
    public String description(){return biome+" / "+terrain+" / "+material+" / "+time+" / "+fluid+" / "+life;}
    private static JsonObject block(String id){JsonObject o=new JsonObject();o.addProperty("Name","minecraft:"+id);return o;}
    private static JsonObject layer(String id,int height){JsonObject o=new JsonObject();o.addProperty("block","minecraft:"+id);o.addProperty("height",height);return o;}
    public LevelStem stem(MinecraftServer server){
        var ops=RegistryOps.create(JsonOps.INSTANCE,server.registryAccess());
        JsonObject root=new JsonObject(),generator=new JsonObject();
        root.addProperty("type",(time.equals("overworld")?"minecraft:":"ourmagic:")+time);
        root.add("generator",generator);
        if(terrain.equals("flat")){
            if(!fluid.equals("water")||!life.equals("normal"))throw new IllegalArgumentException("Flat terrain does not support fluid or life modifiers.");
            generator.addProperty("type","minecraft:flat");
            JsonObject settings=new JsonObject();generator.add("settings",settings);
            settings.addProperty("biome","minecraft:"+biome);settings.addProperty("features",false);settings.addProperty("lakes",false);
            settings.add("structure_overrides",new JsonArray());
            JsonArray layers=new JsonArray();layers.add(layer("bedrock",1));layers.add(layer(material.equals("natural")?"stone":material,120));layers.add(layer("dirt",3));layers.add(layer("grass_block",1));settings.add("layers",layers);
        }else{
            generator.addProperty("type","minecraft:noise");
            JsonObject source=new JsonObject();source.addProperty("type","minecraft:fixed");source.addProperty("biome","minecraft:"+biome);generator.add("biome_source",source);
            if(material.equals("natural")&&fluid.equals("water")&&life.equals("normal"))generator.addProperty("settings","minecraft:"+terrain);
            else{
                var registry=server.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS);
                var original=registry.getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,new ResourceLocation("minecraft",terrain)));
                JsonObject settings=net.minecraft.world.level.levelgen.NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops,original).getOrThrow(false,msg->{throw new IllegalStateException(msg);}).getAsJsonObject();
                if(!material.equals("natural")){
                    settings.add("default_block",block(material));settings.addProperty("ore_veins_enabled",false);
                    // Keep the biome surface rule; replace explicit deep stone/stone rules with the selected material.
                    replaceStone(settings.get("surface_rule"),material);
                }
                if(!fluid.equals("water")){settings.add("default_fluid",block(fluid));settings.addProperty("aquifers_enabled",false);}
                if(life.equals("no_initial_mobs"))settings.addProperty("disable_mob_generation",true);
                generator.add("settings",settings);
            }
        }
        return LevelStem.CODEC.parse(ops,root).getOrThrow(false,msg->{throw new IllegalArgumentException(msg);});
    }
    private static void replaceStone(JsonElement element,String material){
        if(element==null)return;
        if(element.isJsonObject()){
            JsonObject obj=element.getAsJsonObject();
            if(obj.has("Name")&&obj.get("Name").isJsonPrimitive()){
                String name=obj.get("Name").getAsString();
                if(name.equals("minecraft:stone")||name.equals("minecraft:deepslate"))obj.addProperty("Name","minecraft:"+material);
            }
            for(var entry:obj.entrySet())replaceStone(entry.getValue(),material);
        }else if(element.isJsonArray())for(JsonElement child:element.getAsJsonArray())replaceStone(child,material);
    }
}
