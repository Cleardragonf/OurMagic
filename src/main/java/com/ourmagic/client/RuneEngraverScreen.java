package com.ourmagic.client;
import com.ourmagic.ui.RuneEngraverMenu;
import com.ourmagic.runic.RuneEngraverEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class RuneEngraverScreen extends ResponsiveContainerScreen<RuneEngraverMenu>{
 private Button engrave,rune,collect;
 public RuneEngraverScreen(RuneEngraverMenu m,Inventory inv,Component title){super(m,inv,title);imageWidth=220;imageHeight=216;}
 private void send(int id){if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
 @Override protected void init(){super.init();
  engrave=addRenderableWidget(ArcaneButton.arcane(Component.literal("Apply inscription"),b->send(0)).bounds(leftPos+8,topPos+83,100,18).build());
  rune=addRenderableWidget(ArcaneButton.arcane(Component.literal("Apply / select rune"),b->send(1)).bounds(leftPos+112,topPos+83,100,18).build());
  collect=addRenderableWidget(ArcaneButton.arcane(Component.literal("Collect output"),b->send(2)).bounds(leftPos+60,topPos+104,100,18).build());
 }
 @Override protected void containerTick(){super.containerTick();engrave.active=menu.state()==0;rune.active=menu.state()==0;collect.active=menu.state()==2;}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
  ArcaneUi.frame(g,leftPos,topPos,imageWidth,imageHeight,0xFF7A45B5);
  for(var slot:menu.slots)ArcaneUi.slot(g,leftPos+slot.x-1,topPos+slot.y-1);
  g.fill(leftPos+8,topPos+72,leftPos+212,topPos+78,0xFF292133);
  g.fill(leftPos+8,topPos+72,leftPos+8+204*menu.progress()/100,topPos+78,0xFFB88AFF);
  if(minecraft!=null&&minecraft.level!=null&&minecraft.level.getBlockEntity(menu.pos) instanceof RuneEngraverEntity e)g.renderItem(e.displayItem(),leftPos+102,topPos+51);
 }
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){
  g.drawCenteredString(font,"Rune Engraver",110,8,0xFFEBD6FF);
  g.drawString(font,"Scriptorium tier: "+menu.tier(),8,23,0xFFBFA7D8,false);
  g.drawString(font,"Grimoire ->",128,35,0xFFEBD6FF,false);
  g.drawString(font,"Equipment in selected hotbar slot",8,45,0xFFEBD6FF,false);
  g.drawString(font,menu.state()==1?"Engraving...":menu.state()==2?"Ready to collect":"Ready",8,60,0xFFE7C477,false);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float partial){renderBackground(g);int x=designMouseX(mx),y=designMouseY(my);pushResponsivePose(g);super.render(g,x,y,partial);renderTooltip(g,x,y);popResponsivePose(g);}
}
