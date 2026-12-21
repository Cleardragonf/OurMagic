package com.ourmagic.network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public record CulinaryDataPacket(CompoundTag data){
 public static void encode(CulinaryDataPacket p,FriendlyByteBuf b){b.writeNbt(p.data);}
 public static CulinaryDataPacket decode(FriendlyByteBuf b){var data=b.readNbt();return new CulinaryDataPacket(data==null?new CompoundTag():data);}
 public static void handle(CulinaryDataPacket p,Supplier<NetworkEvent.Context> ctx){
  net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->()->com.ourmagic.client.CookbookScreen.acceptMastery(p.data));
  ctx.get().setPacketHandled(true);
 }
}