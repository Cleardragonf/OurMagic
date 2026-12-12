package com.ourmagic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Shared Spellcraft texture-backed button; vanilla input and narration are retained. */
final class ArcaneButton extends Button {
    private static final ResourceLocation NORMAL = tex("button_normal.png");
    private static final ResourceLocation HOVER = tex("button_selected.png");
    private static final ResourceLocation DISABLED = tex("button_disabled.png");

    private ArcaneButton(int x,int y,int w,int h,Component label,OnPress press) {
        super(x,y,w,h,label,press,DEFAULT_NARRATION);
    }
    private static ResourceLocation tex(String name) {
        return new ResourceLocation("ourmagic","textures/gui/spellcraft/generated/"+name);
    }
    static Builder arcane(Component label,OnPress press) { return new Builder(label,press); }
    static final class Builder {
        private final Component label;
        private final OnPress press;
        private int x,y,w=150,h=20;
        Builder(Component label,OnPress press) { this.label=label; this.press=press; }
        Builder bounds(int x,int y,int w,int h) { this.x=x;this.y=y;this.w=w;this.h=h;return this; }
        ArcaneButton build() { return new ArcaneButton(x,y,w,h,label,press); }
    }
    @Override protected void renderWidget(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        ResourceLocation texture = !active?DISABLED:isHoveredOrFocused()?HOVER:NORMAL;
        // Preserve corner proportions on wide and narrow buttons via horizontal slicing.
        int cap=Math.min(width/2,Math.max(2,height*8/32));
        int middle=width-2*cap;
        g.blit(texture,getX(),getY(),cap,height,0,0,8,32,112,32);
        if(middle>0) g.blit(texture,getX()+cap,getY(),middle,height,8,0,96,32,112,32);
        g.blit(texture,getX()+width-cap,getY(),cap,height,104,0,8,32,112,32);
        var font=Minecraft.getInstance().font;
        String text=ArcaneUi.fit(font,getMessage().getString(),Math.max(1,width-2*cap-2));
        g.drawCenteredString(font,text,getX()+width/2,getY()+(height-font.lineHeight)/2,
                !active?0xFF9C8DAA:isHoveredOrFocused()?0xFFFFFFFF:0xFFEBD6FF);
    }
}
