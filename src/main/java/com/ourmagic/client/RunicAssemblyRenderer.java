package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.runic.RunicAssemblyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Displays real component stacks in stable blueprint slots and contracts them into the fused output. */
public final class RunicAssemblyRenderer implements BlockEntityRenderer<RunicAssemblyEntity>{
    public RunicAssemblyRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(RunicAssemblyEntity e,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(e.getLevel()==null)return;
        float time=(e.getLevel().getGameTime()%24000)+partial;
        if(e.hasOutput()){
            draw(e,e.displayOutput(),poses,buffers,light,overlay,.5,1.20+Math.sin(time*.08)*.025,.5,time*1.2f,.72f,false);
            return;
        }
        int count=e.blueprint().slots.size();
        float progress=e.fusionProgress(partial);
        float lift=(float)Math.sin(Math.PI*progress);
        float converge=progress<.35f?0:Math.min(1,(progress-.35f)/.65f);
        converge=converge*converge*(3-2*converge);
        for(int i=0;i<count;i++){
            ItemStack stack=e.component(i);
            if(stack.isEmpty())continue;
            // Larger armor blueprints use two staggered concentric rings.
            int outer=Math.min(count,9);
            boolean inner=i>=outer;
            int ringCount=inner?count-outer:outer;
            int index=inner?i-outer:i;
            double angle=2*Math.PI*index/ringCount+(inner?.25:0);
            if(e.fusing())angle+=progress*Math.PI*2;
            double radius=(inner?.23:count<=4?.30:.43)*(1-converge);
            double x=.5+Math.cos(angle)*radius,z=.5+Math.sin(angle)*radius;
            double y=1.12+(inner?.13:0)+lift*.7+.12*converge;
            float size=(count<=4?.36f:count<=9?.25f:.19f)*(1-.5f*converge);
            draw(e,stack,poses,buffers,light,overlay,x,y,z,(float)Math.toDegrees(angle)+90,size,true);
        }
    }
    private static void draw(RunicAssemblyEntity e,ItemStack stack,PoseStack poses,MultiBufferSource buffers,int light,int overlay,
                             double x,double y,double z,float rotation,float scale,boolean flat){
        if(stack.isEmpty())return;
        poses.pushPose();poses.translate(x,y,z);poses.mulPose(Axis.YP.rotationDegrees(rotation));
        if(flat)poses.mulPose(Axis.XP.rotationDegrees(90));
        poses.scale(scale,scale,scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,poses,buffers,e.getLevel(),0);
        poses.popPose();
    }
}
