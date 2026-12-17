package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.runic.AsuranManuscriptItem;
import com.ourmagic.runic.RuneEngraverEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** Asuran-font glyphs gather above the displayed equipment and descend to its surface. */
public final class RuneEngraverRenderer implements BlockEntityRenderer<RuneEngraverEntity>{
    public RuneEngraverRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(RuneEngraverEntity e,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!e.occupied()||e.getLevel()==null)return;
        float p=e.progress(partial);
        float time=(e.getLevel().getGameTime()%24000)+partial;
        var mc=Minecraft.getInstance();
        pose.pushPose();pose.translate(.5,1.12,.5);pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(.78f,.78f,.78f);
        mc.getItemRenderer().renderStatic(e.displayItem(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,e.getLevel(),0);
        pose.popPose();
        if(!e.active())return;
        String text=e.glyphText();
        if(text.isBlank())return;
        // Long inscriptions scroll through in bounded windows; the item retains the full original text.
        int window=24;
        int offset=Math.min(Math.max(0,text.length()-window),(int)(p*Math.max(0,text.length()-window)));
        String visible=text.substring(offset,Math.min(text.length(),offset+window));
        int count=visible.length();
        float alignment=Math.max(0,Math.min(1,(p-.35f)/.45f));
        float descent=Math.max(0,Math.min(1,(p-.80f)/.20f));
        Font font=mc.font;
        for(int i=0;i<count;i++){
            if(Character.isWhitespace(visible.charAt(i)))continue;
            if(p<.35f&&(i+1)/(float)count>p/.35f)continue;
            double a=2*Math.PI*i/count+time*.10;
            double x=.5+Math.cos(a)*.34*(1-alignment);
            double z=.5+Math.sin(a)*.34*(1-alignment)+(i-(count-1)/2.0)*(.68/Math.max(1,count))*alignment;
            double y=1.26+.48*(1-descent)+Math.sin(a*2)*.08*(1-alignment);
            pose.pushPose();pose.translate(x,y,z);
            pose.mulPose(Axis.XP.rotationDegrees(-90));pose.mulPose(Axis.ZP.rotationDegrees(90));
            float scale=.024f*(1-.45f*descent);
            pose.scale(scale,-scale,scale);
            var glyph=AsuranManuscriptItem.glyphs(String.valueOf(visible.charAt(i)));
            font.drawInBatch(glyph,-font.width(glyph)/2f,0,e.glyphColor()|0xff000000,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
