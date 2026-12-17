package com.ourmagic.network;

import com.ourmagic.magic.GrimoireRealms;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record GrimoireTravelSelectPacket(InteractionHand hand,String address){
    public static void encode(GrimoireTravelSelectPacket p,FriendlyByteBuf b){b.writeEnum(p.hand);b.writeUtf(p.address,128);}
    public static GrimoireTravelSelectPacket decode(FriendlyByteBuf b){return new GrimoireTravelSelectPacket(b.readEnum(InteractionHand.class),b.readUtf(128));}
    public static void handle(GrimoireTravelSelectPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();
        c.enqueueWork(()->{
            var player=c.getSender();if(player==null)return;
            var book=player.getItemInHand(p.hand);
            if(!GrimoireRealms.select(book,p.address))return;
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();player.inventoryMenu.broadcastChanges();
        });c.setPacketHandled(true);
    }
}
