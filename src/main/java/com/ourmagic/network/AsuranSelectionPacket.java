package com.ourmagic.network;
import com.ourmagic.registry.ModItems;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.runic.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record AsuranSelectionPacket(BlockPos pos,String text){
    public static void encode(AsuranSelectionPacket p,FriendlyByteBuf b){b.writeBlockPos(p.pos);b.writeUtf(p.text,48);}
    public static AsuranSelectionPacket decode(FriendlyByteBuf b){return new AsuranSelectionPacket(b.readBlockPos(),b.readUtf(48));}
    public static void handle(AsuranSelectionPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();c.enqueueWork(()->{
            var player=c.getSender();if(player==null)return;
            var level=player.serverLevel();
            if(!level.hasChunkAt(p.pos)||player.distanceToSqr(p.pos.getX()+.5,p.pos.getY()+.5,p.pos.getZ()+.5)>36
                ||!level.getBlockState(p.pos).is(ModBlocks.RUNE_ENGRAVER.get()))return;
            var book=player.getOffhandItem();
            if(!book.is(ModItems.GRIMOIRE.get()))return;
            var expression=AsuranLanguage.parse(p.text).orElse(null);
            var study=RunicScriptoriumPattern.validate(level,p.pos);
            if(expression==null||!expression.known(book)||!study.complete()||study.study().tier()<expression.tier()){
                player.displayClientMessage(Component.literal("Invalid expression, missing knowledge or study tier"),false);return;
            }
            book.getOrCreateTag().putString("SelectedAsuran",expression.text());
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();player.inventoryMenu.broadcastChanges();
            player.displayClientMessage(Component.literal("Selected "+expression.text()+"; hold equipment and right-click engraver to inscribe"),false);
        });c.setPacketHandled(true);
    }
}
