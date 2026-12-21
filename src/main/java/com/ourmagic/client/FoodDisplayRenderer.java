package com.ourmagic.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.block.entity.FoodDisplayEntity;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
public final class FoodDisplayRenderer implements BlockEntityRenderer<FoodDisplayEntity> {
 public FoodDisplayRenderer(BlockEntityRendererProvider.Context c){}
 @Override public void render(FoodDisplayEntity d,float partial,PoseStack pose,MultiBufferSource buffer,int light,int overlay){
  if(d.getLevel()==null)return;boolean platter=d.getBlockState().is(ModBlocks.SERVING_PLATTER.get())||d.getBlockState().is(ModBlocks.FEAST_PLATTER.get())||d.getBlockState().is(ModBlocks.EVERWARM_PLATTER.get());
  for(int i=0;i<d.capacity();i++){if(d.item(i).isEmpty())continue;pose.pushPose();
   double x=platter&&d.capacity()==1?.5:(i%2==0?.33:.67),z=platter&&d.capacity()==1?.5:(i/2==0?.33:.67);
   pose.translate(x,platter?.16:.52,z);pose.mulPose(Axis.YP.rotationDegrees(i*35F));pose.mulPose(Axis.XP.rotationDegrees(90));
   float scale=platter&&d.capacity()==1?.70F:.37F;pose.scale(scale,scale,scale);
   Minecraft.getInstance().getItemRenderer().renderStatic(d.item(i),ItemDisplayContext.FIXED,light,overlay,pose,buffer,d.getLevel(),i);
   pose.popPose();
  }
 }
}

