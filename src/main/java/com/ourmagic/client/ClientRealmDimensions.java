package com.ourmagic.client;
public final class ClientRealmDimensions{
    public static void add(net.minecraft.resources.ResourceLocation id){
        var connection=net.minecraft.client.Minecraft.getInstance().getConnection();
        if(connection!=null)connection.levels().add(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,id));
    }
}
