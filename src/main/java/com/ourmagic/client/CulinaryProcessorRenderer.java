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
        double height=switch(station){case MILL->.83;case MORTAR->.43;case MIXER->.49;case CROCK->.82;};
        // Render separately moving solid vanilla-material parts, no custom texture dependency.
        pose.pushPose();pose.translate(.5,0,.5);
        switch(station){
            case MILL->{
                pose.mulPose(Axis.YP.rotationDegrees(e.busy()?(float)(time*12%360):0));
                solid(pose,b,light,overlay,net.minecraft.world.level.block.Blocks.OAK_PLANKS,-.07,.70,-.07,.14,.13,.45);
                solid(pose,b,light,overlay,net.minecraft.world.level.block.Blocks.OAK_PLANKS,-.055,.82,.31,.11,.15,.11);
            }
            case MORTAR->{
                pose.translate(0,e.busy()?Math.sin(time*.20)*.05:0,0);
                pose.mulPose(Axis.ZP.rotationDegrees(e.busy()?(float)Math.sin(time*.14)*15:10));
                solid(pose,b,light,overlay,net.minecraft.world.level.block.Blocks.SMOOTH_STONE,-.065,.20,-.065,.13,.43,.13);
            }
            case MIXER->{
                if(e.busy()){
                    pose.mulPose(Axis.YP.rotationDegrees((float)(time*10%360)));
                    pose.translate(.10,0,0);pose.mulPose(Axis.ZP.rotationDegrees(23));
                    solid(pose,b,light,overlay,net.minecraft.world.level.block.Blocks.OAK_PLANKS,-.025,.28,-.025,.05,.43,.05);
                }
            }
            case CROCK->{
                pose.translate(0,.82,e.busy()?0:.24);
                if(!e.busy())pose.mulPose(Axis.XP.rotationDegrees(45));
                solid(pose,b,light,overlay,net.minecraft.world.level.block.Blocks.OAK_PLANKS,-.375,0,-.375,.75,.12,.75);
            }
        }
        pose.popPose();
        if(station==com.ourmagic.recipe.CulinaryProcessingRecipe.Station.CROCK&&e.busy())return;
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
    private static void solid(PoseStack pose,MultiBufferSource buffers,int light,int overlay,net.minecraft.world.level.block.Block block,double x,double y,double z,double w,double h,double d){
        pose.pushPose();pose.translate(x,y,z);pose.scale((float)w,(float)h,(float)d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(),pose,buffers,light,overlay);
        pose.popPose();
    }
}
