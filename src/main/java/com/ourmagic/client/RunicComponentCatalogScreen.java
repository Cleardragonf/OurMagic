package com.ourmagic.client;
import com.ourmagic.runic.RunicPart;
import com.ourmagic.runic.MoltenMetals;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class RunicComponentCatalogScreen extends Screen {
 private int metal, page;
 private String query="", status="";
 private EditBox search;
 private static final int COLS=6, ROWS=3, SIZE=18;
 public RunicComponentCatalogScreen(){super(Component.literal("Runic Component Catalog"));}
 private String name(Enum<?> e){return e.name().toLowerCase(Locale.ROOT).replace('_',' ');}
 private List<RunicPart> parts(){return Arrays.stream(RunicPart.values()).filter(p->name(p).contains(query.toLowerCase(Locale.ROOT))).toList();}
 private int left(){return (width-222)/2;}
 private int top(){return (height-176)/2;}
 @Override protected void init(){
  int x=left(),y=top();
  search=new EditBox(font,x+8,y+23,206,18,Component.literal("Search components"));
  search.setValue(query);search.setResponder(v->{query=v;page=0;});addRenderableWidget(search);
  addRenderableWidget(Button.builder(Component.literal("<"),b->{metal=Math.floorMod(metal-1,MoltenMetals.values().length);}).bounds(x+8,y+46,24,20).build());
  addRenderableWidget(Button.builder(Component.literal(">"),b->{metal=(metal+1)%MoltenMetals.values().length;}).bounds(x+190,y+46,24,20).build());
  addRenderableWidget(Button.builder(Component.literal("Previous"),b->{page=Math.max(0,page-1);}).bounds(x+8,y+139,72,20).build());
  addRenderableWidget(Button.builder(Component.literal("Next"),b->{if((page+1)*SIZE<parts().size())page++;}).bounds(x+142,y+139,72,20).build());
 }
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  renderBackground(g);int x=left(),y=top();g.fill(x,y,x+222,y+176,0xFF29232D);
  g.drawCenteredString(font,title,x+111,y+8,0xFFFFD49A);
  g.drawCenteredString(font,name(MoltenMetals.values()[metal]),x+111,y+52,0xFFEAD9C3);
  var list=parts();net.minecraft.world.item.ItemStack hovered=null;
  for(int i=0;i<SIZE&&page*SIZE+i<list.size();i++){
   int sx=x+12+(i%COLS)*33,sy=y+70+(i/COLS)*22;
   g.fill(sx,sy,sx+29,sy+20,0xFF514653);
   var stack=list.get(page*SIZE+i).create(MoltenMetals.values()[metal]);g.renderItem(stack,sx+6,sy+2);
   if(mx>=sx&&mx<sx+29&&my>=sy&&my<sy+20)hovered=stack;
  }
  g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(list.size()+SIZE-1)/SIZE),x+111,y+145,0xFFFFFFFF);
  g.drawCenteredString(font,status.isEmpty()?"Click: 1   |   Shift-click: stack":status,x+111,y+164,0xFFEAD9C3);
  super.render(g,mx,my,partial);
  if(hovered!=null)g.renderTooltip(font,hovered,mx,my);
 }
 @Override public boolean mouseClicked(double mx,double my,int button){
  if(button==0){var list=parts();for(int i=0;i<SIZE&&page*SIZE+i<list.size();i++){
   int sx=left()+12+(i%COLS)*33,sy=top()+70+(i/COLS)*22;
   if(mx>=sx&&mx<sx+29&&my>=sy&&my<sy+20){give(list.get(page*SIZE+i));return true;}
  }}
  return super.mouseClicked(mx,my,button);
 }
 private void give(RunicPart part){
  var mc=minecraft;if(mc==null||mc.player==null||mc.gameMode==null||!mc.player.getAbilities().instabuild)return;
  var stack=part.create(MoltenMetals.values()[metal]);if(hasShiftDown())stack.setCount(stack.getMaxStackSize());
  int slot=mc.player.getInventory().getFreeSlot();
  if(slot<0){status="Inventory full";return;}
  mc.gameMode.handleCreativeModeItemAdd(stack,slot<9?slot+36:slot);
  mc.player.getInventory().setItem(slot,stack);
  status="Added "+name(part);
 }
 @Override public boolean isPauseScreen(){return false;}
}
