package com.ourmagic.client;

import com.ourmagic.runic.*;
import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

/** Full paginated inscription, independent of the limited physical model surface. */
public final class AsuranInspectionScreen extends Screen{
    private ItemStack equipment;
    private boolean worn;
    private int selectedSlot;
    private static final net.minecraft.world.entity.EquipmentSlot[] SLOTS={net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.entity.EquipmentSlot.LEGS,net.minecraft.world.entity.EquipmentSlot.FEET};
    private final List<Component> content=new ArrayList<>();
    private final List<FormattedCharSequence> wrapped=new ArrayList<>();
    private int page,rows,left,top,panel;
    private AsuranInspectionScreen(ItemStack stack){super(Component.literal("Asuran Inspection"));equipment=stack;}
    public static void open(ItemStack stack){Minecraft.getInstance().setScreen(new AsuranInspectionScreen(stack));}
    public static void openWorn(){
        var screen=new AsuranInspectionScreen(ItemStack.EMPTY);screen.worn=true;Minecraft.getInstance().setScreen(screen);
    }
    private void choose(int index){selectedSlot=index;page=0;rebuild();}
    @Override protected void init(){
        panel=Math.min(380,width-16);left=(width-panel)/2;top=12;rows=Math.max(1,(height-(worn?110:90))/12);
        rebuild();
        if(worn)for(int i=0;i<4;i++){final int index=i;addRenderableWidget(Button.builder(Component.literal(SLOTS[i].getName()),b->choose(index)).bounds(left+5+i*(panel-10)/4,top+34,(panel-10)/4-2,20).build());}
        addRenderableWidget(Button.builder(Component.literal("Previous"),b->page=Math.max(0,page-1)).bounds(left+8,height-32,75,20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"),b->page=Math.min(pages()-1,page+1)).bounds(left+panel-83,height-32,75,20).build());
    }
    private void rebuild(){
        if(worn&&Minecraft.getInstance().player!=null)equipment=Minecraft.getInstance().player.getItemBySlot(SLOTS[selectedSlot]).copy();
        content.clear();wrapped.clear();
        var k=RunicInscriptions.kind(equipment);
        if(k!=null){
            var stats=RunicEquipmentStats.of(k,equipment);
            content.add(Component.literal(RunicInscriptions.awakened(equipment)?"Empowered":"Dormant or uninscribed"));
            content.add(Component.literal("Capacity "+RunicInscriptions.used(equipment)+"/"+stats.capacity()+" | Conductivity "+stats.conductivity()));
            for(var type:MagicEnergyType.values()){int max=RunicInscriptions.maxCharge(equipment,type);if(max>0)content.add(Component.literal(type.displayName()+" charge "+RunicInscriptions.charge(equipment,type)+"/"+max));}
            for(var rune:RunicInscriptions.runes(equipment))content.add(AsuranManuscriptItem.glyphs(rune.asuran()));
            for(var expression:RunicInscriptions.expressions(equipment)){
                content.add(Component.literal(""));content.add(AsuranManuscriptItem.glyphs(expression.text()));
                var binding=RunicSpellBindings.resolve(expression,k);
                if(binding!=null)content.add(Component.literal("Cast "+RunicSpellBindings.castCost(binding,expression)+" ME"));
            }
            for(var recipe:RunicInscriptions.recipes(equipment)){
                content.add(Component.literal(""));content.add(AsuranManuscriptItem.glyphs(recipe.text()));for(var entry:RunicEnergyProfile.costs(equipment,recipe).entrySet())content.add(Component.literal(entry.getKey().displayName()+" cost "+entry.getValue()+" ME"));
                content.add(Component.literal("Capacity "+recipe.capacity()+" | Tier "+recipe.tier()));
            }
        }
        for(var line:content){if(line.getString().isEmpty())wrapped.add(FormattedCharSequence.EMPTY);else wrapped.addAll(font.split(line,panel-22));}
        page=Math.min(page,pages()-1);
    }
    private int refresh;
    @Override public void tick(){super.tick();if(worn&&++refresh%10==0)rebuild();}
    private int pages(){return Math.max(1,(wrapped.size()+rows-1)/rows);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        renderBackground(g);g.fill(left,top,left+panel,height-8,0xE921192C);
        g.drawCenteredString(font,title,width/2,top+8,0xFFEBD6FF);
        g.drawCenteredString(font,equipment.getHoverName(),width/2,top+22,0xFFCCAAFF);
        for(int i=0;i<rows&&page*rows+i<wrapped.size();i++)g.drawString(font,wrapped.get(page*rows+i),left+11,top+(worn?60:40)+i*12,0xFFE6DDF0,false);
        g.drawCenteredString(font,(page+1)+" / "+pages(),width/2,height-26,0xFFCCAAFF);
        super.render(g,x,y,partial);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){page=Math.max(0,Math.min(pages()-1,page+(delta>0?-1:1)));return true;}
    @Override public boolean isPauseScreen(){return false;}
}
