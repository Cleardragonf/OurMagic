package com.ourmagic.network;

import com.ourmagic.magic.GrimoireRealms;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record GrimoireRealmPacket(InteractionHand hand,boolean remove,String address,String name){
    public static void encode(GrimoireRealmPacket p,FriendlyByteBuf b){b.writeEnum(p.hand);b.writeBoolean(p.remove);b.writeUtf(p.address,128);b.writeUtf(p.name,64);}
    public static GrimoireRealmPacket decode(FriendlyByteBuf b){return new GrimoireRealmPacket(b.readEnum(InteractionHand.class),b.readBoolean(),b.readUtf(128),b.readUtf(64));}
    public static void handle(GrimoireRealmPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();
        c.enqueueWork(()->{
            var player=c.getSender();if(player==null)return;
            var book=player.getItemInHand(p.hand);
            if(!(p.remove?GrimoireRealms.remove(book,p.address):GrimoireRealms.put(book,p.address,p.name)))return;
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();player.inventoryMenu.broadcastChanges();
        });c.setPacketHandled(true);
    }
}
