package com.ourmagic.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import java.util.function.Supplier;
public record CulinaryQueryPacket(){
 public static void encode(CulinaryQueryPacket p,FriendlyByteBuf b){}
 public static CulinaryQueryPacket decode(FriendlyByteBuf b){return new CulinaryQueryPacket();}
 public static void handle(CulinaryQueryPacket p,Supplier<NetworkEvent.Context> ctx){
  var sender=ctx.get().getSender();
  if(sender!=null)ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->sender),new CulinaryDataPacket(com.ourmagic.cooking.CulinaryMastery.snapshot(sender)));
  ctx.get().setPacketHandled(true);
 }
}