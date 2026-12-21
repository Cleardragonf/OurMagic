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
    private int blueprintOffset;
    private boolean draggingBlueprints;
    private static final int VISIBLE=9;
    private int maxOffset(){return Math.max(0,choices.size()-VISIBLE);}
    private void updateChoices(){
        blueprintOffset=Math.max(0,Math.min(maxOffset(),blueprintOffset));
        boolean locked=menu.locked()||menu.hasComponents()||!menu.getCarried().isEmpty();
        for(int i=0;i<choices.size();i++){var b=choices.get(i);b.visible=i>=blueprintOffset&&i<blueprintOffset+VISIBLE;b.setY(topPos+30+(i-blueprintOffset)*19);b.active=b.visible&&!locked&&i!=menu.kind().ordinal();}
    }
    private int thumbHeight(){return Math.max(12,170*VISIBLE/Math.max(VISIBLE,choices.size()));}
    private int thumbY(){return topPos+30+(maxOffset()==0?0:(170-thumbHeight())*blueprintOffset/maxOffset());}
    private void scrollTo(double y){blueprintOffset=(int)Math.round((y-topPos-30-thumbHeight()/2.0)*maxOffset()/Math.max(1,170-thumbHeight()));updateChoices();}
    @Override public boolean mouseScrolled(double x,double y,double delta){double dx=designMouse(x),dy=designMouse(y);if(dx>=leftPos+10&&dx<leftPos+104&&dy>=topPos+30&&dy<topPos+200){blueprintOffset-= (int)Math.signum(delta);updateChoices();return true;}return super.mouseScrolled(x,y,delta);}
    @Override public boolean mouseClicked(double x,double y,int button){double dx=designMouse(x),dy=designMouse(y);if(button==0&&dx>=leftPos+94&&dx<leftPos+103&&dy>=topPos+30&&dy<topPos+200){draggingBlueprints=true;scrollTo(dy);return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(draggingBlueprints&&button==0){scrollTo(designMouse(y));return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){if(draggingBlueprints&&button==0){draggingBlueprints=false;return true;}return super.mouseReleased(x,y,button);}
    public RunicAssemblyScreen(RunicAssemblyMenu m,Inventory inv,Component title){
        super(m,inv,title);imageWidth=340;imageHeight=312;inventoryLabelX=84;inventoryLabelY=218;
    }
    private static String label(String s){StringBuilder b=new StringBuilder();for(String word:s.split("_")){if(b.length()>0)b.append(' ');b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));}return b.toString();}
    private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();choices.clear();
        for(var k:RunicAssembly.values()){
            Button b=addRenderableWidget(ArcaneButton.arcane(Component.literal(label(k.id)),button->send(k.ordinal())).bounds(leftPos+10,topPos+30+k.ordinal()*19,82,18).build());
            choices.add(b);
        }
        updateChoices();
        assemble=addRenderableWidget(ArcaneButton.arcane(Component.literal("Assemble"),b->send(RunicAssemblyMenu.ASSEMBLE)).bounds(leftPos+240,topPos+202,88,18).build());
    }
    @Override protected void containerTick(){
        super.containerTick();updateChoices();
        if(assemble!=null){var preview=menu.preview();assemble.active=!menu.locked()&&!preview.isEmpty();assemble.setMessage(Component.literal(menu.kind()==RunicAssembly.ARROW&&!preview.isEmpty()?"Fuse "+preview.getCount():"Assemble"));}
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        ArcaneUi.frame(g,leftPos,topPos,imageWidth,imageHeight,0xFF7A45B5);
        g.fill(leftPos+95,topPos+30,leftPos+102,topPos+200,0xFF241832);
        g.fill(leftPos+95,thumbY(),leftPos+102,thumbY()+thumbHeight(),0xFF9864C8);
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
