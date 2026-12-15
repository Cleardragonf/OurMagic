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
    public record Profile(String biome,String terrain){}
    public static Profile profile(ItemStack biome,ItemStack terrain){
        String b=biome.isEmpty()?"plains":biome.is(Items.GRASS_BLOCK)?"plains":biome.is(Items.SAND)?"desert":
                biome.is(Items.SNOW_BLOCK)?"snowy_plains":biome.is(Items.JUNGLE_SAPLING)?"jungle":
                biome.is(Items.MYCELIUM)?"mushroom_fields":biome.is(Items.OAK_SAPLING)?"forest":
                biome.is(Items.BLUE_ICE)?"ice_spikes":biome.is(Items.ACACIA_SAPLING)?"savanna":
                biome.is(Items.CHERRY_SAPLING)?"cherry_grove":biome.is(Items.CACTUS)?"badlands":null;
        String t=terrain.isEmpty()||terrain.is(Items.STONE)?"overworld":terrain.is(Items.FEATHER)?"end":
                terrain.is(Items.DEEPSLATE)?"amplified":terrain.is(Items.DIRT)?"overworld":null;
        return b==null||t==null?null:new Profile(b,t);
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
        stack.setHoverName(Component.literal("Realm Address: "+key.location().getPath().substring(6)));
        net.minecraft.nbt.ListTag lore=new net.minecraft.nbt.ListTag();
        for(String line:List.of("Address: "+key.location(),"Biome: "+profile.biome(),"Terrain: "+profile.terrain(),"Reusable gateway offering"))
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
        var settings=access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,new ResourceLocation("minecraft",profile.terrain())));
        var type=access.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD);
        var stem=new LevelStem(type,new NoiseBasedChunkGenerator(new FixedBiomeSource(biome),settings));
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
