package com.ourmagic.magic.ritual;

import com.ourmagic.OurMagic;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.util.*;
import java.util.concurrent.Executor;

@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RealmCreation {
    private static final String DATA="ourmagic_created_realms";
    private RealmCreation(){}
    public static boolean isRealm(ResourceLocation id){
        return id.getNamespace().equals("ourmagic")&&id.getPath().startsWith("realm/");
    }
    private static final class RealmData extends SavedData {
        final Map<ResourceLocation,RealmProfile> addresses=new LinkedHashMap<>();
        static RealmData load(CompoundTag tag){
            RealmData data=new RealmData();
            ListTag list=tag.getList("Addresses",8);
            for(int i=0;i<list.size();i++){
                ResourceLocation id=ResourceLocation.tryParse(list.getString(i));
                if(id!=null&&isRealm(id))data.addresses.put(id,RealmProfile.DEFAULT);
            }
            CompoundTag profiles=tag.getCompound("Profiles");
            for(String key:profiles.getAllKeys()){
                ResourceLocation id=ResourceLocation.tryParse(key);
                if(id!=null&&isRealm(id))data.addresses.put(id,RealmProfile.load(profiles.getCompound(key)));
            }
            return data;
        }
        @Override public CompoundTag save(CompoundTag tag){
            ListTag list=new ListTag();
            CompoundTag profiles=new CompoundTag();
            for(var entry:addresses.entrySet()){list.add(StringTag.valueOf(entry.getKey().toString()));profiles.put(entry.getKey().toString(),entry.getValue().save());}
            tag.put("Profiles",profiles);
            tag.put("Addresses",list);return tag;
        }
    }
    private static RealmData data(MinecraftServer server){
        return server.overworld().getDataStorage().computeIfAbsent(RealmData::load,RealmData::new,DATA);
    }
    @SubscribeEvent public static void restore(ServerStartingEvent event){
        MinecraftServer server=event.getServer();
        for(var entry:data(server).addresses.entrySet()){
            ResourceLocation id=entry.getKey();
            try{open(server,id,entry.getValue());}
            catch(RuntimeException failure){throw new IllegalStateException("Cannot restore OurMagic realm "+id,failure);}
        }
    }
    public static ServerLevel create(ServerLevel source,RealmProfile profile){
        MinecraftServer server=source.getServer();
        if(!server.isSameThread())throw new IllegalStateException("Realm creation must run on server thread");
        RealmData data=data(server);
        if(data.addresses.size()>=32)throw new IllegalStateException("Realm limit reached");
        ResourceLocation id;
        do{id=new ResourceLocation(OurMagic.MOD_ID,"realm/"+UUID.randomUUID());}
        while(data.addresses.containsKey(id)||server.getLevel(ResourceKey.create(Registries.DIMENSION,id))!=null);
        ServerLevel realm=open(server,id,profile);
        data.addresses.put(id,profile);data.setDirty();
        server.overworld().getDataStorage().save();
        return realm;
    }
    private static ServerLevel open(MinecraftServer server,ResourceLocation id,RealmProfile profile){
        ResourceKey<Level> key=ResourceKey.create(Registries.DIMENSION,id);
        ServerLevel existing=server.getLevel(key);
        if(existing!=null)return existing;
        LevelStem template=profile.stem(server);
        LevelStorageSource.LevelStorageAccess storage=ObfuscationReflectionHelper.getPrivateValue(MinecraftServer.class,server,"f_129744_");
        Executor executor=ObfuscationReflectionHelper.getPrivateValue(MinecraftServer.class,server,"f_129738_");
        if(storage==null||executor==null)throw new IllegalStateException("Server world access unavailable");
        ChunkProgressListener progress=new ChunkProgressListener(){
            public void updateSpawnPos(ChunkPos pos){}
            public void onStatusChange(ChunkPos pos,ChunkStatus status){}
            public void start(){}
            public void stop(){}
        };
        ServerLevel realm=new ServerLevel(server,executor,storage,
            new DerivedLevelData(server.getWorldData(),server.getWorldData().overworldData()),
            key,template,progress,false,
            BiomeManager.obfuscateSeed(server.getWorldData().worldGenOptions().seed()),List.of(),false,
            server.overworld().getRandomSequences());
        server.forgeGetWorldMap().put(key,realm);
        server.markWorldsDirty();
        server.overworld().getWorldBorder().addListener(new net.minecraft.world.level.border.BorderChangeListener.DelegateBorderChangeListener(realm.getWorldBorder()));
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(realm));
        return realm;
    }
}
