package com.ourmagic.client;
import com.ourmagic.block.entity.CookingPotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.*;
public final class CookingPotRenderer implements BlockEntityRenderer<CookingPotEntity>{
    public CookingPotRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(CookingPotEntity pot,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(pot.portions()>0) draw(pot,pot.displayMeal(),pose,buffers,light,overlay,.5,.5,.42F);
        else for(int i=0;i<3;i++)draw(pot,pot.displayItem(i),pose,buffers,light,overlay,.5+Math.cos(i*2.094)*.16,.5+Math.sin(i*2.094)*.16,.24F);
    }
    private void draw(CookingPotEntity pot,ItemStack stack,PoseStack pose,MultiBufferSource buffers,int light,int overlay,double x,double z,float scale){
        if(stack.isEmpty())return;
        pose.pushPose();pose.translate(x,.45,z);pose.mulPose(Axis.XP.rotationDegrees(90));pose.scale(scale,scale,scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,pot.getLevel(),0);pose.popPose();
    }
}
