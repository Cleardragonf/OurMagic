package com.ourmagic.client;

import com.ourmagic.ui.ArcaneCrucibleMenu;
import com.ourmagic.runic.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ArcaneCrucibleScreen extends ResponsiveContainerScreen<ArcaneCrucibleMenu>{
    private Button heat,alloy;
    public ArcaneCrucibleScreen(ArcaneCrucibleMenu m,Inventory inv,Component title){
        super(m,inv,title);imageWidth=310;imageHeight=300;
    }
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();
        heat=addRenderableWidget(ArcaneButton.arcane(Component.literal("Heating"),b->send(ArcaneCrucibleMenu.HEAT)).bounds(leftPos+10,topPos+79,130,18).build());
        alloy=addRenderableWidget(ArcaneButton.arcane(Component.literal("Create alloy"),b->send(ArcaneCrucibleMenu.ALLOY)).bounds(leftPos+10,topPos+145,130,18).build());
    }
    @Override protected void containerTick(){
        super.containerTick();
        heat.setMessage(Component.literal(menu.enabled()?"Heating: ON":"Heating: OFF"));
        heat.active=menu.capacity()>0||menu.enabled();
        var r=RunicAlloy.forCatalyst(menu.getSlot(1).getItem().getItem());
        alloy.active=r!=null&&menu.enabled()&&menu.capacity()>0;
    }
    private void bar(GuiGraphics g,int x,int y,int w,int h,int value,int max,int color){
        g.fill(x,y,x+w,y+h,0xFF292133);
        int filled=max<=0?0:(int)Math.min(w,Math.max(0,(long)value*w/max));
        if(filled>0)g.fill(x,y,x+filled,y+h,color);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        ArcaneUi.frame(g,leftPos,topPos,imageWidth,imageHeight,0xFF7A45B5);
        for(var slot:menu.slots)ArcaneUi.slot(g,leftPos+slot.x-1,topPos+slot.y-1);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawCenteredString(font,"Arcane Crucible",imageWidth/2,10,0xFFEBD6FF);
        g.drawString(font,"Smelting / recycling input",10,28,0xFFEBD6FF,false);
        g.drawString(font,menu.temperature()+" / "+menu.maxTemperature()+" C",43,47,0xFFFFB079,false);
        bar(g,43,59,97,7,menu.progress(),40,0xFFE49D55);
        g.drawString(font,"Alloy catalyst",10,101,0xFFEBD6FF,false);
        var r=RunicAlloy.forCatalyst(menu.getSlot(1).getItem().getItem());
        if(r!=null){
            g.drawString(font,r.output.name()+" "+r.temperature+" C",43,113,0xFFE7C477,false);
            int y=124;
            for(var m:MoltenMetals.values())if(r.inputs.containsKey(m)){
                g.drawString(font,m.name()+" "+r.inputs.get(m)+" mB",43,y,menu.molten(m)>=r.inputs.get(m)?0xFFD8F5D4:0xFFFF7777,false);y+=10;
            }
        }else g.drawString(font,"Insert catalyst",43,117,0xFFBFA7D8,false);
        g.drawString(font,"Molten storage",153,28,0xFFEBD6FF,false);
        int y=42;
        for(var m:MoltenMetals.values()){
            g.fill(153,y,160,y+7,m.tint);
            g.drawString(font,m.name(),164,y,0xFFEBD6FF,false);
            g.drawString(font,Integer.toString(menu.molten(m)),300-font.width(Integer.toString(menu.molten(m))),y,0xFFE7C477,false);
            y+=12;
        }
        bar(g,153,128,147,7,menu.total(),menu.capacity(),0xFFE49D55);
        g.drawString(font,menu.total()+" / "+menu.capacity()+" mB",153,139,0xFFEBD6FF,false);
        g.drawString(font,"Arcane "+menu.arcane()+" / 50000 ME",153,153,0xFFC5A5FF,false);
        bar(g,153,164,147,6,menu.arcane(),50000,0xFF9561CE);
        g.drawString(font,"Fire "+menu.fire()+" / 50000 ME",153,174,0xFFFF9C66,false);
        bar(g,153,185,147,6,menu.fire(),50000,0xFFCB6536);
        g.drawString(font,menu.capacity()==0?"Structure incomplete":("Chamber "+menu.width()+"x"+menu.depth()+"x"+menu.height()),10,170,menu.capacity()==0?0xFFFF7777:0xFFD8F5D4,false);
        g.drawString(font,"Cores "+menu.heaters()+" | Stabilizers "+menu.stabilizers(),10,181,0xFFBFA7D8,false);
        g.drawString(font,"Drains "+menu.drains(),10,192,0xFFBFA7D8,false);
        g.drawString(font,"Player inventory",74,205,0xFFEBD6FF,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);int x=designMouseX(mx),y=designMouseY(my);
        pushResponsivePose(g);super.render(g,x,y,partial);renderTooltip(g,x,y);popResponsivePose(g);
    }
}
