package com.ourmagic.client;

import com.ourmagic.magic.GrimoireRealms;
import com.ourmagic.network.GrimoireRealmPacket;
import com.ourmagic.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public final class GrimoireDestinationsScreen extends Screen {
    private final ItemStack book;
    private final InteractionHand hand;
    private boolean portals;
    private int index,left,top,panelW;
    private EditBox name,address;
    private Component status=Component.empty();
    public GrimoireDestinationsScreen(ItemStack book,InteractionHand hand){
        super(Component.literal("Realm and Portal Registry"));this.book=book.copy();this.hand=hand;
    }
    private List<GrimoireRealms.Entry> entries(){
        return GrimoireRealms.entries(book).stream().filter(e->GrimoireRealms.isPortal(e)==portals).toList();
    }
    @Override protected void init(){
        panelW=Math.min(320,width-12);left=(width-panelW)/2;top=Math.max(4,(height-236)/2);
        int third=(panelW-24)/3;
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Realms"),b->switchTab(false)).bounds(left+8,top+26,third,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Portals"),b->switchTab(true)).bounds(left+12+third,top+26,third,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Research"),b->minecraft.setScreen(new GrimoireResearchScreen(book,hand))).bounds(left+16+third*2,top+26,third,20).build());
        name=new EditBox(font,left+10,top+70,panelW-20,18,Component.literal("Name"));name.setMaxLength(64);name.setHint(Component.literal("Destination name"));addRenderableWidget(name);
        address=new EditBox(font,left+10,top+98,panelW-20,18,Component.literal("Address"));address.setMaxLength(128);address.setHint(Component.literal("Address"));addRenderableWidget(address);
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Save"),b->save()).bounds(left+8,top+124,third,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Copy"),b->{minecraft.keyboardHandler.setClipboard(address.getValue());status=Component.literal("Address copied");}).bounds(left+12+third,top+124,third,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Remove"),b->remove()).bounds(left+16+third*2,top+124,third,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Select destination"),b->select(false)).bounds(left+8,top+178,panelW/2-10,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("Clear selection"),b->select(true)).bounds(left+panelW/2+2,top+178,panelW/2-10,20).build());
        int quarter=(panelW-32)/4;
        addRenderableWidget(ArcaneButton.arcane(Component.literal("<"),b->turn(-1)).bounds(left+8,top+154,quarter,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal(">"),b->turn(1)).bounds(left+12+quarter,top+154,quarter,20).build());
        addRenderableWidget(ArcaneButton.arcane(Component.literal("New"),b->{index=entries().size();load();}).bounds(left+16+quarter*2,top+154,quarter*2,20).build());
        load();
    }
    private void switchTab(boolean value){portals=value;index=0;load();}
    private void turn(int delta){index=Math.max(0,Math.min(entries().size(),index+delta));load();}
    private void load(){
        var list=entries();
        if(index<list.size()){var e=list.get(index);name.setValue(e.name());address.setValue(e.address());}
        else{name.setValue("");address.setValue("");}
        status=Component.empty();
    }
    private void save(){
        String key=address.getValue().trim();
        if(key.isEmpty()||GrimoireRealms.isPortal(new GrimoireRealms.Entry(key,""))!=portals){
            status=Component.literal(portals?"Use portal:dimension@x,y,z":"Enter a realm address");return;
        }
        if(!GrimoireRealms.put(book,key,name.getValue())){status=Component.literal("Address invalid or registry full");return;}
        ModNetwork.CHANNEL.sendToServer(new GrimoireRealmPacket(hand,false,key,name.getValue()));
        var list=entries();for(int i=0;i<list.size();i++)if(list.get(i).address().equals(key)){index=i;break;}
        load();status=Component.literal("Destination saved");
    }
    private void select(boolean clear){
        String key=clear?"":address.getValue().trim();
        if(!clear&&(key.isEmpty()||entries().stream().noneMatch(e->e.address().equals(key)))){status=Component.literal("Save the destination first");return;}
        if(!GrimoireRealms.select(book,key))return;
        ModNetwork.CHANNEL.sendToServer(new com.ourmagic.network.GrimoireTravelSelectPacket(hand,key));
        status=Component.literal(clear?"Travel selection cleared":"Active destination selected");
    }
    private void remove(){
        var list=entries();if(index>=list.size())return;
        String key=list.get(index).address();
        if(!GrimoireRealms.remove(book,key))return;
        ModNetwork.CHANNEL.sendToServer(new GrimoireRealmPacket(hand,true,key,""));
        index=Math.min(index,entries().size());load();status=Component.literal("Destination removed");
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);ArcaneUi.frame(g,left,top,panelW,236,0xFFB77BFF);
        g.drawCenteredString(font,portals?"Portal Registry":"Realm Registry",width/2,top+12,0xFFEBD6FF);
        g.drawCenteredString(font,(index<entries().size()?(index+1)+" / "+entries().size():"New destination")+" | "+GrimoireRealms.entries(book).size()+"/128 total",width/2,top+53,0xFFC7A0FF);
        g.drawCenteredString(font,status,width/2,top+220,0xFFC7A0FF);
        String selected=GrimoireRealms.selected(book);
        g.drawCenteredString(font,selected.isEmpty()?"No active destination":selected.equals(address.getValue())?"This destination is active":"Another destination is active",width/2,top+204,0xFFC7A0FF);
        super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
