package com.ourmagic.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.block.entity.HerbDryingRackEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
public final class HerbDryingRackRenderer implements BlockEntityRenderer<HerbDryingRackEntity> {
    public HerbDryingRackRenderer(BlockEntityRendererProvider.Context c){}
    @Override public void render(HerbDryingRackEntity rack,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(rack.contents().isEmpty())return;
        pose.pushPose();pose.translate(.5,.62,.5);
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.sin((rack.getLevel().getGameTime()+partial)*.045)*2F));
        pose.mulPose(Axis.XP.rotationDegrees(90));pose.scale(.72F,.72F,.72F);
        Minecraft.getInstance().getItemRenderer().renderStatic(rack.contents(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,rack.getLevel(),0);
        pose.popPose();
    }
}
