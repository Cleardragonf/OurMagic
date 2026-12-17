package com.ourmagic.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.ourmagic.runic.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;

/** Limb-local font decals follow the same animated parts as the worn plate model. */
public final class AsuranArmorWriting {
    private AsuranArmorWriting(){}
    public static void render(RunicAssembly kind,ItemStack stack,HumanoidModel<?> model,PoseStack pose,MultiBufferSource buffers,int light){
        var lines=AsuranSurfaceWriting.lines(stack);if(lines.isEmpty())return;
        var font=Minecraft.getInstance().font;
        pose.pushPose();
        var limb=switch(kind){case HELMET->model.head;case BOOTS->model.leftLeg;default->model.body;};
        if(model.young){
            if(kind==RunicAssembly.HELMET){pose.scale(.75f,.75f,.75f);pose.translate(0,1,0);}
            else {pose.scale(.5f,.5f,.5f);pose.translate(0,1.5f,0);}
        }
        limb.translateAndRotate(pose);
        float y=switch(kind){case HELMET->-7.5f;case CHESTPLATE->4.5f;case LEGGINGS->10f;case BOOTS->8.8f;default->0;};
        float z=switch(kind){case HELMET->-4.75f;case CHESTPLATE->-3.65f;case LEGGINGS->-3.15f;case BOOTS->-3.55f;default->-3;};
        float width=switch(kind){case BOOTS->4f;case LEGGINGS->7f;default->7.5f;};
        pose.translate(0,y/16f,z/16f);
        // The visible front is negative Z; orient text toward the wearer-facing exterior.
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
        int widest=1;
        for(var line:lines)widest=Math.max(widest,font.width(AsuranManuscriptItem.glyphs(line.text())));
        float scale=Math.min(width/16f/widest,.09f/Math.max(1,lines.size())/10f);
        pose.scale(scale,scale,scale);
        for(int i=0;i<lines.size();i++){
            var line=lines.get(i);var text=AsuranManuscriptItem.glyphs(line.text());
            font.drawInBatch(text,-font.width(text)/2f,i*10f,line.color()|0xff000000,false,pose.last().pose(),buffers,
                Font.DisplayMode.NORMAL,0,line.luminous()?RunicIllumination.FULL_BRIGHT:light);
        }
        pose.popPose();
    }
}
