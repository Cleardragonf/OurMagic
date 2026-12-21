package com.ourmagic.client;
import com.ourmagic.block.CulinaryProcessorBlock;
import com.ourmagic.block.entity.CulinaryProcessorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.*;
public final class CulinaryProcessorRenderer implements BlockEntityRenderer<CulinaryProcessorEntity>{
    public CulinaryProcessorRenderer(BlockEntityRendererProvider.Context c){}
    @Override public void render(CulinaryProcessorEntity e,float partial,PoseStack pose,MultiBufferSource b,int light,int overlay){
        if(e.getLevel()==null)return;
        var station=((CulinaryProcessorBlock)e.getBlockState().getBlock()).station();
        double time=e.getLevel().getGameTime()+partial;
        double height=switch(station){case MILL->.83;case MORTAR->.43;case MIXER->.49;case CROCK->.96;};
        for(int i=0;i<3;i++){
            ItemStack item=e.displayItem(i);
            if(item.isEmpty())continue;
            double a=i*2.094+(e.busy()&&station!=com.ourmagic.recipe.CulinaryProcessingRecipe.Station.CROCK?time*.15:0);
            pose.pushPose();pose.translate(.5+Math.cos(a)*.15,height,.5+Math.sin(a)*.15);
            pose.mulPose(Axis.YP.rotationDegrees((float)(a*57.2958)));
            pose.mulPose(Axis.XP.rotationDegrees(90));pose.scale(.24F,.24F,.24F);
            Minecraft.getInstance().getItemRenderer().renderStatic(item,ItemDisplayContext.FIXED,light,overlay,pose,b,e.getLevel(),i);
            pose.popPose();
        }
    }
}
