package com.ourmagic.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

/** Shared pixel-aligned chrome for OurMagic screens. */
final class ArcaneUi {
    private ArcaneUi() {}
    static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x,y,x+w,y+1,c);
        g.fill(x,y+h-1,x+w,y+h,c);
        g.fill(x,y,x+1,y+h,c);
        g.fill(x+w-1,y,x+w,y+h,c);
    }
    static void frame(GuiGraphics g,int x,int y,int w,int h,int accent) {
        g.fill(x,y,x+w,y+h,0xFA100D19);
        border(g,x,y,w,h,0xFF8551BD);
        border(g,x+3,y+3,w-6,h-6,0xFF352347);
        for (int dx : new int[]{0,w-10}) {
            for (int dy : new int[]{0,h-2}) g.fill(x+dx,y+dy,x+dx+10,y+dy+2,accent);
        }
        for (int dx : new int[]{0,w-2}) {
            for (int dy : new int[]{0,h-10}) g.fill(x+dx,y+dy,x+dx+2,y+dy+10,accent);
        }
    }
    static void slot(GuiGraphics g,int x,int y) {
        g.fill(x,y,x+18,y+18,0xFF21172F);
        border(g,x,y,18,18,0xFF594175);
        g.fill(x+1,y+1,x+17,y+2,0xFF0C0913);
    }
    static String fit(Font font,String text,int width) {
        return font.width(text)<=width ? text : font.plainSubstrByWidth(text,Math.max(0,width-font.width("...")))+"...";
    }
}
