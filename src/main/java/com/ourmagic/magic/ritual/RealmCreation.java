package com.ourmagic.magic.ritual;

import commoble.infiniverse.api.InfiniverseAPI;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

public final class RealmCreation {
    private RealmCreation(){}
    public static boolean isRealm(ResourceLocation id){
        return id.getNamespace().equals("ourmagic")&&id.getPath().startsWith("realm/");
    }
    public static ServerLevel create(ServerLevel source){
        var server=source.getServer();
        long count=0;
        for(ServerLevel level:server.getAllLevels())if(isRealm(level.dimension().location()))count++;
        if(count>=32)throw new IllegalStateException("Realm limit reached");
        var template=server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)
            .get(new ResourceLocation("ourmagic","arcane_realm"));
        if(template==null)throw new IllegalStateException("Realm template missing");
        ResourceKey<Level> key;
        do{key=ResourceKey.create(Registries.DIMENSION,new ResourceLocation("ourmagic","realm/"+java.util.UUID.randomUUID().toString()));}
        while(server.getLevel(key)!=null);
        return InfiniverseAPI.get().getOrCreateLevel(server,key,()->new LevelStem(template.type(),template.generator()));
    }
}
