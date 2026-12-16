package com.ourmagic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Client-only, looping demonstration. Never casts a gameplay spell. */
final class GuideSpellPreview {
    private static Level level;
    private static LivingEntity caster, target;
    private static final int WIDTH = 212, HEIGHT = 124;
    private GuideSpellPreview() {}
    static void clear() { level = null; caster = null; target = null; }
    static int render(GuiGraphics g, Font font, int x, int y, GuideBookContent.Visual visual) {
        Minecraft mc = Minecraft.getInstance();
        if (level != mc.level) { clear(); level = mc.level; }
        if (level != null && caster == null) caster = EntityType.VILLAGER.create(level);
        if (level != null && target == null) target = EntityType.ZOMBIE.create(level);
        boolean area = visual == GuideBookContent.Visual.PREVIEW_AREA;
        boolean self = visual == GuideBookContent.Visual.PREVIEW_SELF;
        double t = (System.nanoTime() / 1_000_000L % 4000L) / 4000.0;
        g.fill(x,y,x+WIDTH,y+116,0xFF171124);
        g.fill(x+4,y+72,x+WIDTH-4,y+99,0xFF34462C);
        ArcaneUi.border(g,x,y,WIDTH,116,0xFF9365B1);
        g.drawCenteredString(font,self ? "Self • Heal" : area ? "Area • targeting" : "Target • targeting",x+106,y+6,0xFFFFD66B);
        if (caster != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+48,y+88,29,-18,0,caster);
        if (!self && target != null) InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+164,y+88,29,18,0,target);
        int color = self ? 0xFF80FFAA : 0xFFC68BFF;
        if (t < .23) {
            ring(g,x+48,y+79,8+20*t,color,t);
        } else if (t < .78) {
            if (self) {
                for (int i=0;i<16;i++) {
                    double a=i*2.399+t*9;
                    dot(g,x+48+(int)(Math.cos(a)*17),y+76-(int)((t*90+i*9)%48),color);
                }
            } else if (area) {
                ring(g,x+48,y+84,12+46*Math.min(1,(t-.23)*3),color,t);
            } else {
                ring(g,x+164,y+65,15,color,t);
                for(int i=0;i<9;i++) dot(g,x+164+(int)(Math.cos(i*2.399+t*8)*20),y+65+(int)(Math.sin(i*2.399+t*8)*17),color);
            }
        }
        g.drawCenteredString(font,t<.23?"Preparing":t<.78?"Effect / selection":"Repeating",x+106,y+103,0xFFEBD6FF);
        return y+HEIGHT;
    }
    private static void ring(GuiGraphics g,int x,int y,double radius,int color,double t) {
        for(int i=0;i<32;i++) {
            double a=i*Math.PI/16+t*3;
            dot(g,x+(int)(Math.cos(a)*radius),y+(int)(Math.sin(a)*radius*.35),color);
        }
    }
    private static void dot(GuiGraphics g,int x,int y,int color) {
        g.fill(x-1,y-1,x+2,y+2,color);
    }
}
