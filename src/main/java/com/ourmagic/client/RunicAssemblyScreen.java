package com.ourmagic.client;
import com.ourmagic.ui.RunicAssemblyMenu;
import com.ourmagic.runic.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.ArrayList;
import java.util.List;
public final class RunicAssemblyScreen extends ResponsiveContainerScreen<RunicAssemblyMenu>{
    private final List<Button> choices=new ArrayList<>();
    private Button assemble;
    private int blueprintPage;
    public RunicAssemblyScreen(RunicAssemblyMenu m,Inventory inv,Component title){
        super(m,inv,title);imageWidth=340;imageHeight=312;inventoryLabelX=84;inventoryLabelY=218;
    }
    private static String label(String s){StringBuilder b=new StringBuilder();for(String word:s.split("_")){if(b.length()>0)b.append(' ');b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));}return b.toString();}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();choices.clear();
        for(var k:RunicAssembly.values()){
            Button b=addRenderableWidget(ArcaneButton.arcane(Component.literal(label(k.id)),button->send(k.ordinal())).bounds(leftPos+10,topPos+30+(k.ordinal()%8)*19,86,18).build());
            choices.add(b);
        }
        addRenderableWidget(ArcaneButton.arcane(Component.literal("More blueprints"),b->blueprintPage=(blueprintPage+1)%((RunicAssembly.values().length+7)/8)).bounds(leftPos+10,topPos+184,86,18).build());
        assemble=addRenderableWidget(ArcaneButton.arcane(Component.literal("Assemble"),b->send(RunicAssemblyMenu.ASSEMBLE)).bounds(leftPos+240,topPos+202,88,18).build());
    }
    @Override protected void containerTick(){
        super.containerTick();boolean locked=menu.locked()||menu.hasComponents()||!menu.getCarried().isEmpty();
        for(int i=0;i<choices.size();i++){choices.get(i).visible=i/8==blueprintPage;choices.get(i).active=!locked&&i!=menu.kind().ordinal();}
        if(assemble!=null){var preview=menu.preview();assemble.active=!menu.locked()&&!preview.isEmpty();assemble.setMessage(Component.literal(menu.kind()==RunicAssembly.ARROW&&!preview.isEmpty()?"Fuse "+preview.getCount():"Assemble"));}
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        ArcaneUi.frame(g,leftPos,topPos,imageWidth,imageHeight,0xFF7A45B5);
        for(var slot:menu.slots)if(slot.isActive())ArcaneUi.slot(g,leftPos+slot.x-1,topPos+slot.y-1);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawCenteredString(font,"Runic Assembly Altar",imageWidth/2,10,0xFFEBD6FF);
        g.drawString(font,label(menu.kind().id),105,23,0xFFE7C477,false);
        int missing=0;
        for(int i=0;i<menu.kind().slots.size();i++){
            var def=menu.kind().slots.get(i);var slot=menu.getSlot(i);
            boolean filled=slot.hasItem();if(!filled&&!def.optional())missing++;
            String name=label(def.name())+(def.optional()?"*":"");
            g.drawString(font,ArcaneUi.fit(font,name,91),slot.x+19,slot.y+4,filled?0xFFD8F5D4:def.optional()?0xFFBFA7D8:0xFFEBD6FF,false);
        }
        g.drawString(font,menu.kind()==RunicAssembly.ARROW?"Batch inputs":"* Optional",105,202,0xFFBFA7D8,false);
        var preview=menu.preview();
        if(!preview.isEmpty()){
            g.renderItem(preview,12,202);
            var stats=RunicEquipmentStats.of(menu.kind(),preview);
            g.drawString(font,"Dur "+stats.durability()+" / Rune "+stats.capacity(),105,213,0xFFE7C477,false);
        }else g.drawString(font,missing+" required missing",162,202,0xFFBFA7D8,false);
        g.drawString(font,"Inventory",10,218,0xFFEBD6FF,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);int x=designMouseX(mx),y=designMouseY(my);
        pushResponsivePose(g);super.render(g,x,y,partial);renderTooltip(g,x,y);popResponsivePose(g);
    }
}
