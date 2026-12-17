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
    public static void encode(AsuranSelectionPacket p,FriendlyByteBuf b){b.writeBlockPos(p.pos);b.writeUtf(p.text,256);}
    public static AsuranSelectionPacket decode(FriendlyByteBuf b){return new AsuranSelectionPacket(b.readBlockPos(),b.readUtf(256));}
    public static void handle(AsuranSelectionPacket p,Supplier<NetworkEvent.Context> supplier){
        var c=supplier.get();c.enqueueWork(()->{
            var player=c.getSender();if(player==null)return;
            var level=player.serverLevel();
            if(!level.hasChunkAt(p.pos)||player.distanceToSqr(p.pos.getX()+.5,p.pos.getY()+.5,p.pos.getZ()+.5)>36
                ||!level.getBlockState(p.pos).is(ModBlocks.RUNE_ENGRAVER.get()))return;
            var book=player.getOffhandItem();
            if(!book.is(ModItems.GRIMOIRE.get()))return;
            var study=RunicScriptoriumPattern.validate(level,p.pos);
            var reference=AsuranLibrary.reference(level,study,book);
            var recipe=AsuranSpellRecipe.parse(p.text).orElse(null);
            if(recipe!=null){
                if(!study.complete()||study.study().tier()<recipe.tier()){player.displayClientMessage(Component.literal("Insufficient Scriptorium tier"),false);return;}
                if(!recipe.known(reference)){
                    if(!com.ourmagic.magic.SpellIngredients.has(player.getInventory(),recipe.recipe())||!recipe.study(book)){
                        player.displayClientMessage(Component.literal("Research original spell and supply its ingredients"),false);return;
                    }
                    com.ourmagic.magic.SpellIngredients.consume(player.getInventory(),recipe.recipe());
                    player.displayClientMessage(Component.literal("Asuran terminology study advanced; repeat until learned"),false);
                }else{
                    book.getOrCreateTag().putString("SelectedAsuranRecipe",recipe.key());book.getOrCreateTag().remove("SelectedAsuran");
                    player.displayClientMessage(Component.literal("Prepared inscription").append(" ").append(AsuranManuscriptItem.glyphs(recipe.text())),false);
                }
                player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();return;
            }
            var translation=AsuranLibrary.translate(p.text,reference);
            if(!translation.valid()){
                player.displayClientMessage(Component.literal(translation.missing().isEmpty()?"Invalid Asuran grammar":"Missing translation: "+String.join(", ",translation.missing())),false);return;
            }
            var expression=AsuranLanguage.parse(translation.canonical()).orElse(null);
            if(expression==null||!expression.known(reference)||!study.complete()||study.study().tier()<expression.tier()){
                player.displayClientMessage(Component.literal("Invalid expression, missing knowledge or study tier"),false);return;
            }
            book.getOrCreateTag().putString("SelectedAsuran",expression.text());book.getOrCreateTag().remove("SelectedAsuranRecipe");
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();player.inventoryMenu.broadcastChanges();
            player.displayClientMessage(Component.literal("Selected ").append(AsuranManuscriptItem.glyphs(expression.text())).append("; hold equipment and right-click engraver to inscribe"),false);
        });c.setPacketHandled(true);
    }
}
