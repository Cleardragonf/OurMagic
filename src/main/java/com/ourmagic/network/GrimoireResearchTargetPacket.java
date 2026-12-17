package com.ourmagic.network;

import com.ourmagic.magic.GrimoireKnowledge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record GrimoireResearchTargetPacket(InteractionHand hand, boolean talisman, String key) {
    public static void encode(GrimoireResearchTargetPacket p,FriendlyByteBuf b){b.writeEnum(p.hand);b.writeBoolean(p.talisman);b.writeUtf(p.key,256);}
    public static GrimoireResearchTargetPacket decode(FriendlyByteBuf b){return new GrimoireResearchTargetPacket(b.readEnum(InteractionHand.class),b.readBoolean(),b.readUtf(256));}
    public static void handle(GrimoireResearchTargetPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();
        c.enqueueWork(()->{
            var player=c.getSender();
            if(player==null)return;
            var book=player.getItemInHand(p.hand);
            if(!GrimoireKnowledge.select(book,p.talisman,p.key))return;
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.inventoryMenu.broadcastChanges();
        });
        c.setPacketHandled(true);
    }
}
