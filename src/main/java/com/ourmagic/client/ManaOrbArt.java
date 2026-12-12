package com.ourmagic.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Three independent, high-resolution layers; the frame and glass are painted once. */
final class ManaOrbArt {
    private static final int SIZE = 256, CENTER = 128, INNER = 86;
    private static final ResourceLocation GLASS = id("glass"), SAND = id("sand"), FRAME = id("frame");
    private static DynamicTexture sand;
    private static long lastUpdate;
    private static double lastFill = -1;
    private static final double[] PX = new double[260], PY = new double[260], SEED = new double[260];
    static {
        java.util.Random random = new java.util.Random(13232);
        for (int i = 0; i < PX.length; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * (INNER - 2);
            PX[i] = Math.cos(a) * r;
            PY[i] = Math.sin(a) * r;
            SEED[i] = random.nextDouble() * Math.PI * 2;
        }
    }
    private ManaOrbArt() {}
    private static ResourceLocation id(String layer) {
        return new ResourceLocation("ourmagic", "dynamic/mana_orb_" + layer);
    }
    private static Color c(int rgb) { return new Color(rgb); }
    private static Ellipse2D circle(double r) { return new Ellipse2D.Double(-r,-r,2*r,2*r); }
    private static Graphics2D painter(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(CENTER,CENTER);
        return g;
    }
    private static void ring(Graphics2D g,double r,float width,Paint paint) {
        g.setPaint(paint); g.setStroke(new BasicStroke(width)); g.draw(circle(r));
    }
    private static void jewel(Graphics2D g,double x,double y,double angle,double w,double h) {
        AffineTransform old = g.getTransform();
        g.translate(x,y); g.rotate(angle);
        Path2D gem = new Path2D.Double();
        gem.moveTo(0,-h); gem.lineTo(w,0); gem.lineTo(0,h); gem.lineTo(-w,0); gem.closePath();
        g.setPaint(new GradientPaint(0,(float)-h,c(0xffedff),0,(float)h,c(0x48156f)));
        g.fill(gem); g.setStroke(new BasicStroke(2)); g.setColor(c(0xe2aeff)); g.draw(gem);
        Path2D facet = new Path2D.Double();
        facet.moveTo(0,-h+2); facet.lineTo(0,h-2); facet.lineTo(-w+2,0); facet.closePath();
        g.setPaint(new GradientPaint((float)-w,0,c(0xa854e8),0,0,c(0xefd2ff))); g.fill(facet);
        g.setColor(c(0xffedff)); g.setStroke(new BasicStroke(1)); g.draw(new Line2D.Double(0,-h+2,-w+2,0));
        g.setTransform(old);
    }
    private static BufferedImage glass() {
        BufferedImage image = new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = painter(image);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(-27,-31),120,
                new float[]{0,.45f,1},new Color[]{new Color(100,65,140,62),new Color(70,45,100,42),new Color(42,24,68,26)}));
        g.fill(circle(INNER+2));
        g.setColor(new Color(169,111,226,35));
        g.setStroke(new BasicStroke(1));
        g.draw(circle(INNER-8)); g.draw(circle(INNER-13));
        g.dispose(); return image;
    }
    private static BufferedImage frame() {
        BufferedImage image = new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = painter(image);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(0,0),124,
                new float[]{0,.72f,.82f,1},new Color[]{new Color(0,0,0,0),new Color(0,0,0,0),
                new Color(137,63,226,90),new Color(137,63,226,0)}));
        g.fill(circle(124));
        ring(g,98,15,new Color(92,45,136,115));
        ring(g,103,2,c(0x7543a0));
        ring(g,97,10,new LinearGradientPaint(-80,-90,80,90,
                new float[]{0,.2f,.4f,.65f,.85f,1},new Color[]{c(0xf2caff),c(0x74379d),c(0xca86f4),
                c(0x361444),c(0xa969db),c(0xe0a9ff)}));
        ring(g,91,2,c(0xe0b1ff));
        ring(g,88,2,c(0x35174f));
        ring(g,108,1,c(0x6e458c));
        for (int i=0;i<24;i++) {
            AffineTransform old=g.getTransform(); g.rotate(i*Math.PI/12);
            g.setColor(i%3==0?c(0xe9c88b):c(0xb77ae6)); g.setStroke(new BasicStroke(1.5f));
            g.draw(new Line2D.Double(0,-105,0,-100));
            if(i%3==0) {
                Path2D rune=new Path2D.Double(); rune.moveTo(-3,-109); rune.lineTo(0,-113); rune.lineTo(3,-109);
                g.draw(rune);
            }
            g.setTransform(old);
        }
        for(int i=0;i<4;i++) {
            double a=i*Math.PI/2;
            AffineTransform old=g.getTransform(); g.rotate(a);
            for(int sign:new int[]{-1,1}) {
                Path2D vine=new Path2D.Double();
                vine.moveTo(sign*8,-99); vine.curveTo(sign*20,-117,sign*42,-108,sign*37,-91);
                vine.curveTo(sign*33,-83,sign*25,-91,sign*29,-96);
                g.setStroke(new BasicStroke(4,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND)); g.setColor(c(0x34154a)); g.draw(vine);
                g.setStroke(new BasicStroke(1.6f)); g.setColor(c(0xc58bf0)); g.draw(vine);
            }
            g.setTransform(old);
            jewel(g,Math.sin(a)*101,-Math.cos(a)*101,a, i%2==0?11:9,i%2==0?20:15);
        }
        // Thin reflected arcs over the animated sand, not baked into the fill.
        Shape oldClip=g.getClip(); g.clip(circle(INNER));
        g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(242,224,255,95)); g.draw(new Arc2D.Double(-79,-79,158,158,110,66,Arc2D.OPEN));
        g.setColor(new Color(185,137,245,65)); g.draw(new Arc2D.Double(-80,-80,160,160,278,45,Arc2D.OPEN));
        g.setColor(new Color(245,229,255,40)); g.fill(new Ellipse2D.Double(-56,-58,14,30));
        g.setClip(oldClip); g.dispose(); return image;
    }
    private static DynamicTexture texture(BufferedImage image) {
        NativeImage pixels=new NativeImage(SIZE,SIZE,false);
        for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) {
            int argb=image.getRGB(x,y);
            pixels.setPixelRGBA(x,y,(argb & 0xff00ff00)|((argb & 0xff)<<16)|((argb>>16)&0xff));
        }
        return new DynamicTexture(pixels);
    }
    private static void init(Minecraft mc) {
        if(sand!=null) return;
        mc.getTextureManager().register(GLASS,texture(glass()));
        mc.getTextureManager().register(FRAME,texture(frame()));
        sand=new DynamicTexture(SIZE,SIZE,true);
        mc.getTextureManager().register(SAND,sand);
    }
    private static double surface(double x,double fill,double tilt,double time) {
        double fade=Math.min(1,Math.min(fill,1-fill)*8);
        return INNER-2*INNER*fill + fade*(tilt*x + 2.5*Math.sin(x*.055+time*3));
    }
    private static void updateSand(double fill,double tilt,long now) {
        if(lastFill>=0 && now-lastUpdate<33_000_000L) return;
        lastUpdate=now; lastFill=fill;
        double time=(now%60_000_000_000L)/1e9;
        NativeImage img=sand.getPixels();
        if(img==null) return;
        double[] heights=new double[SIZE];
        for(int x=0;x<SIZE;x++) heights[x]=surface(x-CENTER,fill,tilt,time);
        for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) {
            double dx=x-CENTER,dy=y-CENTER,d2=dx*dx+dy*dy;
            double h=heights[x];
            if(d2>INNER*INNER||fill<=0||(fill<.999&&dy<h)) {img.setPixelRGBA(x,y,0); continue;}
            double depth=Math.max(0,Math.min(1,(dy-h)/(INNER*1.55)));
            double shade=1-.27*d2/(INNER*INNER);
            int r=(int)((112-55*depth)*shade), green=(int)((231-178*depth)*shade), b=(int)((255-63*depth)*shade);
            if(fill<.999&&dy-h<1.8) {r=207;green=249;b=255;}
            img.setPixelRGBA(x,y,0xb8000000|(b<<16)|(green<<8)|r);
        }
        // Stable individual grains drift with the wave instead of random frame flicker.
        for(int i=0;i<PX.length;i++) {
            int x=(int)(PX[i]+Math.sin(time*1.1+SEED[i])*4+ CENTER);
            int y=(int)(PY[i]+Math.cos(time*.8+SEED[i])*3+tilt*PX[i]*.25+CENTER);
            if(x<1||x>=SIZE-1||y<1||y>=SIZE-1) continue;
            if((img.getPixelRGBA(x,y)>>>24)==0) continue;
            int light=(int)(135+120*(.5+.5*Math.sin(time*2+SEED[i])));
            img.setPixelRGBA(x,y,0xff000000|(255<<16)|(light<<8)|light);
            if(i%5==0&&(img.getPixelRGBA(x+1,y)>>>24)!=0) img.setPixelRGBA(x+1,y,0xffe9dba8);
        }
        sand.upload();
    }
    static void draw(GuiGraphics g,Minecraft mc,int cx,int cy,int size,double fill,double tilt,long now) {
        init(mc); updateSand(fill,tilt,now);
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc();
        int x=cx-size/2,y=cy-size/2;
        g.blit(GLASS,x,y,size,size,0,0,SIZE,SIZE,SIZE,SIZE);
        g.blit(SAND,x,y,size,size,0,0,SIZE,SIZE,SIZE,SIZE);
        g.blit(FRAME,x,y,size,size,0,0,SIZE,SIZE,SIZE,SIZE);
        RenderSystem.disableBlend();
    }
}
