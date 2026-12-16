package com.ourmagic.network;

import com.ourmagic.magic.GrimoireKnowledge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Only the currently held, matching physical book may be edited. */
public record GrimoireJournalPacket(InteractionHand hand,int page,String previous,String value,ItemStack expected) {
    public static void encode(GrimoireJournalPacket p,FriendlyByteBuf b){
        b.writeEnum(p.hand);b.writeVarInt(p.page);b.writeUtf(p.previous,240);b.writeUtf(p.value,240);b.writeItem(p.expected);
    }
    public static GrimoireJournalPacket decode(FriendlyByteBuf b){
        return new GrimoireJournalPacket(b.readEnum(InteractionHand.class),b.readVarInt(),b.readUtf(240),b.readUtf(240),b.readItem());
    }
    public static void handle(GrimoireJournalPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();
        c.enqueueWork(()->{
            var player=c.getSender();if(player==null)return;
            var book=player.getItemInHand(p.hand);
            if(!ItemStack.isSameItemSameTags(book,p.expected)||!GrimoireKnowledge.journal(book,p.page).equals(p.previous)
                ||!GrimoireKnowledge.writeJournal(book,p.page,p.value))return;
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();player.inventoryMenu.broadcastChanges();
        });
        c.setPacketHandled(true);
    }
}
