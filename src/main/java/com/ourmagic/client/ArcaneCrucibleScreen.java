package com.ourmagic.client;

import com.ourmagic.ui.ArcaneCrucibleMenu;
import com.ourmagic.runic.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ArcaneCrucibleScreen extends ResponsiveContainerScreen<ArcaneCrucibleMenu>{
    private Button heat,alloy,prev,next;
    public ArcaneCrucibleScreen(ArcaneCrucibleMenu m,Inventory inv,Component title){
        super(m,inv,title);imageWidth=374;imageHeight=312;
    }
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();
        prev=addRenderableWidget(ArcaneButton.arcane(Component.literal("<"),b->send(ArcaneCrucibleMenu.PREV)).bounds(leftPos+10,topPos+184,22,18).build());
        next=addRenderableWidget(ArcaneButton.arcane(Component.literal(">"),b->send(ArcaneCrucibleMenu.NEXT)).bounds(leftPos+75,topPos+184,22,18).build());
        heat=addRenderableWidget(ArcaneButton.arcane(Component.literal("Heating"),b->send(ArcaneCrucibleMenu.HEAT)).bounds(leftPos+110,topPos+79,105,18).build());
        alloy=addRenderableWidget(ArcaneButton.arcane(Component.literal("Create alloy"),b->send(ArcaneCrucibleMenu.ALLOY)).bounds(leftPos+110,topPos+166,105,18).build());
    }
    @Override protected void containerTick(){
        super.containerTick();
        heat.setMessage(Component.literal(menu.enabled()?"Heating: ON":"Heating: OFF"));
        heat.active=menu.capacity()>0||menu.enabled();
        var r=RunicAlloy.forCatalyst(menu.getSlot(ArcaneCrucibleMenu.CATALYST).getItem().getItem());
        alloy.active=r!=null&&menu.enabled()&&menu.capacity()>0;
        prev.active=menu.page()>0&&menu.getCarried().isEmpty();next.active=menu.page()+1<menu.pages()&&menu.getCarried().isEmpty();
    }
    private void bar(GuiGraphics g,int x,int y,int w,int h,int value,int max,int color){
        g.fill(x,y,x+w,y+h,0xFF292133);
        int filled=max<=0?0:(int)Math.min(w,Math.max(0,(long)value*w/max));
        if(filled>0)g.fill(x,y,x+filled,y+h,color);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        ArcaneUi.frame(g,leftPos,topPos,imageWidth,imageHeight,0xFF7A45B5);
        for(var slot:menu.slots)if(slot.isActive())ArcaneUi.slot(g,leftPos+slot.x-1,topPos+slot.y-1);
        for(int i=0;i<ArcaneCrucibleMenu.PAGE_SIZE;i++){
            int index=menu.page()*ArcaneCrucibleMenu.PAGE_SIZE+i;
            if(index>=ArcaneCrucibleMenu.INPUTS)break;
            var slot=menu.getSlot(index);if(!slot.isActive())continue;
            bar(g,leftPos+slot.x,topPos+slot.y+17,16,2,menu.progress(i),40,0xFFE49D55);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawCenteredString(font,"Arcane Crucible",imageWidth/2,10,0xFFEBD6FF);
        g.drawString(font,"Smelting inputs",10,25,0xFFEBD6FF,false);
        g.drawString(font,menu.limit()+" active slots",10,36,0xFFBFA7D8,false);
        g.drawCenteredString(font,(menu.page()+1)+"/"+menu.pages(),53,189,0xFFEBD6FF);
        if(menu.accessible()>menu.limit())g.drawString(font,"Overflow: retrieve",10,205,0xFFFF7777,false);
        g.drawString(font,"Temperature",110,28,0xFFEBD6FF,false);
        g.drawString(font,menu.temperature()+" / "+menu.maxTemperature()+" C",110,43,0xFFFFB079,false);
        bar(g,110,57,105,7,menu.temperature(),menu.maxTemperature(),0xFFE49D55);
        g.drawString(font,"Base Fire "+menu.baseFireRate()+" ME/s",110,67,0xFFBFA7D8,false);
        g.drawString(font,"Alloy catalyst",110,107,0xFFEBD6FF,false);
        var r=RunicAlloy.forCatalyst(menu.getSlot(ArcaneCrucibleMenu.CATALYST).getItem().getItem());
        if(r!=null){
            g.drawString(font,ArcaneUi.fit(font,r.output.name()+" "+r.temperature+" C",79),135,126,0xFFE7C477,false);
            int y=143;for(var m:MoltenMetals.values())if(r.inputs.containsKey(m)){
                g.drawString(font,m.name()+" "+r.inputs.get(m)+" mB",110,y,menu.molten(m)>=r.inputs.get(m)?0xFFD8F5D4:0xFFFF7777,false);y+=10;}
        }else g.drawString(font,"Insert catalyst",135,130,0xFFBFA7D8,false);
        g.drawString(font,menu.capacity()==0?"Structure incomplete":("Chamber "+menu.width()+"x"+menu.depth()+"x"+menu.height()),110,190,menu.capacity()==0?0xFFFF7777:0xFFD8F5D4,false);
        g.drawString(font,"Cores "+menu.heaters()+" / Stabilizers "+menu.stabilizers(),110,201,0xFFBFA7D8,false);
        g.drawString(font,"Molten storage",226,28,0xFFEBD6FF,false);
        int y=42;
        for(var m:MoltenMetals.values()){
            g.fill(226,y,233,y+7,m.tint);g.drawString(font,m.name(),237,y,0xFFEBD6FF,false);
            String amount=Integer.toString(menu.molten(m));g.drawString(font,amount,364-font.width(amount),y,0xFFE7C477,false);y+=12;
        }
        bar(g,226,128,138,7,menu.total(),menu.capacity(),0xFFE49D55);
        g.drawString(font,menu.total()+" / "+menu.capacity()+" mB",226,139,0xFFEBD6FF,false);
        g.drawString(font,"Arcane "+menu.arcane()+" / 50000 ME",226,153,0xFFC5A5FF,false);
        bar(g,226,164,138,6,menu.arcane(),50000,0xFF9561CE);
        g.drawString(font,"Fire "+menu.fire()+" / 50000 ME",226,174,0xFFFF9C66,false);
        bar(g,226,185,138,6,menu.fire(),50000,0xFFCB6536);
        g.drawString(font,"Drains "+menu.drains(),226,201,0xFFBFA7D8,false);
        g.drawString(font,"Player inventory",106,217,0xFFEBD6FF,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);int x=designMouseX(mx),y=designMouseY(my);
        pushResponsivePose(g);super.render(g,x,y,partial);renderTooltip(g,x,y);popResponsivePose(g);
    }
}
