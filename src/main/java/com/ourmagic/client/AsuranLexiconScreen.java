package com.ourmagic.client;
import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.runic.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class AsuranLexiconScreen extends Screen{
    private final ItemStack book;private final InteractionHand hand;private int page;
    public AsuranLexiconScreen(ItemStack book,InteractionHand hand){super(Component.literal("Asuran Lexicon"));this.book=book.copy();this.hand=hand;}
    @Override protected void init(){
        addRenderableWidget(Button.builder(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(width/2-100,height/2+65,40,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->page=Math.min(AsuranLanguage.Word.values().length-1,page+1)).bounds(width/2+60,height/2+65,40,20).build());
        addRenderableWidget(Button.builder(Component.literal("Research"),b->minecraft.setScreen(new GrimoireResearchScreen(book,hand))).bounds(width/2-55,height/2+65,110,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);int w=Math.min(width-12,300),x=(width-w)/2,y=height/2-95;
        ArcaneUi.frame(g,x,y,w,190,0xFFB77BFF);
        var word=AsuranLanguage.Word.values()[page];int stage=GrimoireKnowledge.stage(book,word.key());
        g.drawCenteredString(font,"Asuran Lexicon",width/2,y+12,0xFFEBD6FF);
        g.drawCenteredString(font,AsuranManuscriptItem.glyphs(word.name()),width/2,y+38,0xFFDDBBFF);
        g.drawCenteredString(font,AsuranManuscriptItem.translate(book,word),width/2,y+62,0xFFEBD6FF);
        g.drawCenteredString(font,"Research "+stage+"/3 | Study tier "+word.tier(),width/2,y+84,0xFFE1BD70);
        g.drawCenteredString(font,(page+1)+" / "+AsuranLanguage.Word.values().length,width/2,y+108,0xFFEBD6FF);
        super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
