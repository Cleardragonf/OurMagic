package com.ourmagic.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;
import java.util.function.Supplier;
public record RealmDimensionPacket(ResourceLocation id){
    public static void encode(RealmDimensionPacket p,FriendlyByteBuf b){b.writeResourceLocation(p.id);}
    public static RealmDimensionPacket decode(FriendlyByteBuf b){return new RealmDimensionPacket(b.readResourceLocation());}
    public static void handle(RealmDimensionPacket p,Supplier<NetworkEvent.Context> supplier){
        var context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.ourmagic.client.ClientRealmDimensions.add(p.id)));
        context.setPacketHandled(true);
    }
}
