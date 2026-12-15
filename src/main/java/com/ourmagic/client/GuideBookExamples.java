package com.ourmagic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Consumer;

final class GuideBookExamples {
    private static net.minecraft.world.level.Level previewLevel;
    private static com.ourmagic.entity.WarlockEntity previewWarlock;
    static void clearPreview(){previewWarlock=null;previewLevel=null;}
    private static com.ourmagic.entity.WarlockEntity warlock(Minecraft mc){
        if(previewLevel!=mc.level){clearPreview();previewLevel=mc.level;}
        if(previewWarlock==null&&mc.level!=null)previewWarlock=com.ourmagic.registry.ModEntities.WARLOCK.get().create(mc.level);
        return previewWarlock;
    }
    private static final int WHITE=0xFFEBD6FF,GOLD=0xFFFFD66B,CYAN=0xFF55E8FF,GREEN=0xFF80FFAA;
    private static void text(GuiGraphics g,Font f,String s,int x,int y,int color){g.drawString(f,s,x,y,color,false);}
    private static void button(GuiGraphics g,Font f,String s,int x,int y,int w,int h){
        g.fill(x,y,x+w,y+h,0xFF53445F);ArcaneUi.border(g,x,y,w,h,0xFF9D83B1);
        g.drawCenteredString(f,s,x+w/2,y+(h-8)/2,WHITE);
    }
    private static void hit(int mx,int my,int x,int y,int w,int h,Consumer<List<Component>> tip,String... lines){
        if(mx>=x&&mx<x+w&&my>=y&&my<y+h)tip.accept(java.util.Arrays.stream(lines).map(s->(Component)Component.literal(s)).toList());
    }
    static int render(GuiGraphics g,Font f,GuideBookContent.Visual v,int x,int y,int mx,int my,Consumer<List<Component>> tip){
        if(v==GuideBookContent.Visual.WARD_CORE_UI){
            // Same design coordinates as WardCoreScreen, scaled to fit a guide leaf.
            double scale=212.0/470;
            g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale((float)scale,(float)scale,1);
            g.fill(0,0,470,318,0xFF100819);ArcaneUi.border(g,0,0,470,318,CYAN);
            g.drawCenteredString(f,"WARD CORE",235,12,WHITE);
            g.drawCenteredString(f,"0, 64, 0",235,26,WHITE);
            button(g,f,"Shape: Sphere",18,54,118,20);
            button(g,f,"−",146,54,24,20);button(g,f,"Radius 8/8",174,54,92,20);button(g,f,"+",270,54,24,20);button(g,f,"Outline",378,54,74,20);
            text(g,f,"Example territory",18,82,GREEN);text(g,f,"1 Ward Stone  •  1/4 modules  •  0 perimeter links",18,95,WHITE);
            String[] energy={"Arcane","Dark","Fire","Water","Earth","Life","Storm"};
            for(int j=0;j<7;j++){int px=18+j%4*90,py=110+j/4*22;text(g,f,energy[j],px,py,WHITE);g.fill(px,py+10,px+82,py+15,0xFF281832);g.fill(px,py+10,px+50,py+15,CYAN);}
            text(g,f,"Installed Ward Modules",18,148,GOLD);
            text(g,f,"Hover ward name for mana requirements",250,148,WHITE);
            text(g,f,"Light",18,166,WHITE);text(g,f,"Environment",190,166,WHITE);
            button(g,f,"−",300,164,20,18);button(g,f,"Lv.1",324,164,42,18);button(g,f,"+",370,164,20,18);button(g,f,"ON",394,164,38,18);button(g,f,"X",436,164,20,18);
            text(g,f,"Perimeter stones are optional for Sphere and Cube.",18,274,WHITE);
            button(g,f,"Refresh",18,290,70,18);button(g,f,"Close",382,290,70,18);
            g.pose().popPose();
            int px=(int)((mx-x)/scale),py=(int)((my-y)/scale);
            if(mx>=x&&my>=y&&mx<x+212&&my<y+144){
                hit(px,py,0,0,470,40,tip,"Ward Core","Coordinates of this core.");
                hit(px,py,18,54,118,20,tip,"Shape","Cycle Sphere, Cube or Custom.");
                hit(px,py,146,54,148,20,tip,"Radius","Adjust territory size within the core limit.");
                hit(px,py,378,54,74,20,tip,"Outline","Display the protected boundary.");
                hit(px,py,18,80,434,27,tip,"Territory status","Protected blocks, stone count, module slots and perimeter links.");
                for(int j=0;j<7;j++)hit(px,py,18+j%4*90,110+j/4*22,82,20,tip,energy[j]+" mana","Stored energy compared with capacity.");
                hit(px,py,18,164,280,18,tip,"Installed module","Hover the name in the real screen for passive and activation costs.");
                hit(px,py,300,164,90,18,tip,"Module level","Use minus and plus. Hold Shift to change ten levels.");
                hit(px,py,394,164,38,18,tip,"Enable / disable","Toggle this protection.");
                hit(px,py,436,164,20,18,tip,"Remove","Remove the installed module.");
                hit(px,py,18,290,70,18,tip,"Refresh","Request current ward data.");
                hit(px,py,382,290,70,18,tip,"Close","Return to the world.");
            }
            return y+154;
        }
        g.fill(x,y,x+212,y+116,0xFF171124);ArcaneUi.border(g,x,y,212,116,0xFF9365B1);
        if(v==GuideBookContent.Visual.SCRY_VIEW){
            g.drawCenteredString(f,"1. Scry Target → 2. Scry Self",x+106,y+6,GOLD);
            button(g,f,"Choose Scry Mark",x+6,y+22,96,17);
            button(g,f,"Location: Home",x+6,y+42,96,17);button(g,f,"Entity: Ally",x+6,y+61,96,17);
            g.fill(x+108,y+22,x+206,y+78,0xFF607E9A);
            g.fill(x+108,y+49,x+206,y+78,0xFF426B39);
            g.fill(x+132,y+40,x+164,y+65,0xFF9D8059);
            g.fill(x+108,y+78,x+206,y+111,0xFF100819);
            text(g,f,"Scrying: Home",x+112,y+81,WHITE);text(g,f,"1  2  3  4",x+112,y+92,GOLD);text(g,f,"Time 12.0s",x+112,y+102,CYAN);
            hit(mx,my,x+6,y+22,96,56,tip,"Choose Scry Mark","Cast Scry Self to select a saved player or location.");
            hit(mx,my,x+108,y+22,98,56,tip,"Remote vision","View the marked location or player.");
            hit(mx,my,x+108,y+78,98,33,tip,"Vision controls","1 Previous • 2 Next • 3 Renew • 4 Exit");
        }else{
            Minecraft mc=Minecraft.getInstance();
            if(v==GuideBookContent.Visual.WARLOCK_HUNT){
                g.drawCenteredString(f,"Warlock Hunt",x+106,y+7,0xFFB36CDB);
                g.drawCenteredString(f,"Hostile magic is tracking you.",x+106,y+19,WHITE);
                g.fill(x+4,y+70,x+208,y+112,0xFF34462C);
            }
            if(mc.level!=null){
                var mob=warlock(mc);
                if(mob!=null){
                    if(v==GuideBookContent.Visual.WARLOCK_VIEW)InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+106,y+105,43,0,0,mob);
                    else{
                        InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+48,y+102,26,0,0,mob);
                        InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+164,y+102,26,0,0,mob);
                    }
                }
            }
            if(v==GuideBookContent.Visual.WARLOCK_HUNT){
                text(g,f,"→",x+76,y+70,GOLD);text(g,f,"←",x+128,y+70,GOLD);text(g,f,"YOU",x+96,y+85,WHITE);
                hit(mx,my,x,y,212,116,tip,"Warlock Hunt","The title warns you that hostile warlocks have spawned and target you.","Illustrated example: Normal difficulty.");
            }else hit(mx,my,x,y,212,116,tip,"Warlock","Actual mob model and texture. Hostile spellcaster.");
        }
        return y+124;
    }
}
