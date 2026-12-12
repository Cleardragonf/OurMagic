package com.ourmagic.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

/** Shared pixel-aligned chrome for OurMagic screens. */
final class ArcaneUi {
    private ArcaneUi() {}
    private static final net.minecraft.resources.ResourceLocation ATLAS = new net.minecraft.resources.ResourceLocation("ourmagic", "textures/gui/spellcraft/generated/spellcraft_atlas.png");
    static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x,y,x+w,y+1,c);
        g.fill(x,y+h-1,x+w,y+h,c);
        g.fill(x,y,x+1,y+h,c);
        g.fill(x+w-1,y,x+w,y+h,c);
    }
    private static final net.minecraft.resources.ResourceLocation FRAME = new net.minecraft.resources.ResourceLocation("ourmagic", "textures/gui/spellcraft/generated/foreground_frame.png");
    static void frame(GuiGraphics g,int x,int y,int w,int h,int accent) {
        // Use the original Spellcraft art, not a flat recolored rectangle.
        if(w<48 || h<48) {
            frame(g,x,y,w,h,accent,0xFA100D19);
            return;
        }
        g.fillGradient(x,y,x+w,y+h,0xFF241633,0xFF100D19);
        int cap=20, sw=360, sh=286, sourceCap=32;
        int[] xs={x,x+cap,x+w-cap,x+w}, ys={y,y+cap,y+h-cap,y+h};
        int[] us={0,sourceCap,sw-sourceCap,sw}, vs={0,sourceCap,sh-sourceCap,sh};
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        for(int row=0;row<3;row++) for(int col=0;col<3;col++) {
            if(row==1 && col==1) continue;
            g.blit(FRAME,xs[col],ys[row],xs[col+1]-xs[col],ys[row+1]-ys[row],
                    us[col],vs[row],us[col+1]-us[col],vs[row+1]-vs[row],sw,sh);
        }
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    /** HUD-only variant retains the frame but allows the world to show through. */
    static void hudFrame(GuiGraphics g,int x,int y,int w,int h,int accent) {
        frame(g,x,y,w,h,accent,0x99100D19);
    }
    private static void frame(GuiGraphics g,int x,int y,int w,int h,int accent,int background) {
        g.fill(x,y,x+w,y+h,background);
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
        g.blit(ATLAS, x, y, 18, 18, 28, 578, 72, 70, 1536, 1024);
    }
    static String fit(Font font,String text,int width) {
        return font.width(text)<=width ? text : font.plainSubstrByWidth(text,Math.max(0,width-font.width("...")))+"...";
    }
}
