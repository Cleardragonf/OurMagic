package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.runic.AsuraStationEntity;
import com.ourmagic.runic.RunicInscriptions;
import com.ourmagic.runic.AsuranManuscriptItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;

public final class AsuraPedestalRenderer implements BlockEntityRenderer<AsuraStationEntity>{
    public AsuraPedestalRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(AsuraStationEntity e,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var stack=e.displayItem();if(stack.isEmpty()||e.getLevel()==null)return;
        float time=e.getLevel().getGameTime()+partial;
        boolean active=e.ritualProgress()>0;
        float rise=active?Math.min(1,e.ritualProgress()/30f):0;
        pose.pushPose();
        pose.translate(.5,1.25+rise*.45+Math.sin(time*.09)*.06,.5);
        pose.mulPose(Axis.YP.rotationDegrees(time*(active?5:1.5f)%360));
        pose.scale(.75f,.75f,.75f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,e.getLevel(),0);
        pose.popPose();
        if(!active)return;
        var font=Minecraft.getInstance().font;
        var expressions=RunicInscriptions.expressions(stack);
        int index=0;
        for(var expression:expressions){
            pose.pushPose();pose.translate(.5,1.1+index*.16,.5);
            pose.mulPose(Axis.YP.rotationDegrees(time*2+index*45));
            pose.translate(0,0,.85);
            pose.scale(.018f,-.018f,.018f);
            var text=AsuranManuscriptItem.glyphs(expression.text());
            font.drawInBatch(text,-font.width(text)/2f,0,expression.energyType().color()|0xff000000,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,RunicIllumination.FULL_BRIGHT);
            pose.popPose();index++;
        }
        for(var recipe:RunicInscriptions.recipes(stack)){
            pose.pushPose();pose.translate(.5,1.1+index*.16,.5);
            pose.mulPose(Axis.YP.rotationDegrees(time*2+index*45));pose.translate(0,0,.85);
            pose.scale(.012f,-.012f,.012f);
            var text=AsuranManuscriptItem.glyphs(recipe.text().substring(0,Math.min(36,recipe.text().length())));
            font.drawInBatch(text,-font.width(text)/2f,0,recipe.element().color()|0xff000000,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,RunicIllumination.FULL_BRIGHT);
            pose.popPose();index++;
        }
    }
}
