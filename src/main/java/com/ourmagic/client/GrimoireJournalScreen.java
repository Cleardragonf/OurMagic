package com.ourmagic.client;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.network.GrimoireJournalPacket;
import com.ourmagic.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class GrimoireJournalScreen extends Screen {
    private final ItemStack book;
    private final InteractionHand hand;
    private int page,left,top,panelW;
    private EditBox editor;
    public GrimoireJournalScreen(ItemStack book,InteractionHand hand){
        super(Component.literal("Wizard's Journal"));this.book=book.copy();this.hand=hand;
    }
    @Override protected void init(){
        panelW=Math.min(320,width-12);left=(width-panelW)/2;top=Math.max(4,(height-174)/2);
        editor=new EditBox(font,left+10,top+48,panelW-20,20,Component.literal("Journal note"));
        editor.setMaxLength(GrimoireKnowledge.JOURNAL_LIMIT);editor.setValue(GrimoireKnowledge.journal(book,page));
        addRenderableWidget(editor);
        int w=(panelW-32)/4;
        addRenderableWidget(ArcaneButton.arcane(Component.literal("<"),b->turn(-1)).bounds(left+10,top+138,w,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Save"),b->save()).bounds(left+14+w,top+138,w,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal(">"),b->turn(1)).bounds(left+18+2*w,top+138,w,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Research"),b->{save();minecraft.setScreen(new GrimoireResearchScreen(book,hand));}).bounds(left+22+3*w,top+138,w,20).build());
        setInitialFocus(editor);
    }
    private void save(){
        if(editor==null)return;
        String old=GrimoireKnowledge.journal(book,page),value=editor.getValue();
        if(old.equals(value))return;
        ItemStack expected=book.copy();
        if(!GrimoireKnowledge.writeJournal(book,page,value))return;
        ModNetwork.CHANNEL.sendToServer(new GrimoireJournalPacket(hand,page,old,value,expected));
    }
    private void turn(int direction){save();page=Math.max(0,Math.min(GrimoireKnowledge.JOURNAL_PAGES-1,page+direction));editor.setValue(GrimoireKnowledge.journal(book,page));}
    @Override public void onClose(){save();super.onClose();}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panelW,174,0xFFB77BFF);
        g.drawCenteredString(font,"Wizard's Journal",width/2,top+12,0xFFEBD6FF);
        g.drawCenteredString(font,"Page "+(page+1)+" / "+GrimoireKnowledge.JOURNAL_PAGES,width/2,top+29,0xFFC7A0FF);
        int y=top+75;
        for(var line:font.split(Component.literal(editor.getValue()),panelW-24)){
            if(y+font.lineHeight>top+124)break;
            g.drawString(font,line,left+12,y,0xFFEBD6FF,false);y+=font.lineHeight+1;
        }
        g.drawString(font,editor.getValue().length()+" / "+GrimoireKnowledge.JOURNAL_LIMIT,left+12,top+126,0xFFC7A0FF,false);
        super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
