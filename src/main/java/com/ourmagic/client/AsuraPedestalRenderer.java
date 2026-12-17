package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ourmagic.runic.AsuraStationEntity;
import com.ourmagic.runic.RunicInscriptions;
import com.ourmagic.runic.AsuranManuscriptItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;

public final class AsuraPedestalRenderer implements BlockEntityRenderer<AsuraStationEntity>{
    public AsuraPedestalRenderer(BlockEntityRendererProvider.Context context){}
    @Override public boolean shouldRenderOffScreen(AsuraStationEntity e){return !e.renderPylon()&&e.ritualProgress()>0;}
    @Override public int getViewDistance(){return 96;}
    @Override public void render(AsuraStationEntity e,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(e.getLevel()==null)return;
        float time=(e.getLevel().getGameTime()%24000)+partial;
        if(e.renderPylon()){
            float charge=e.renderStored()/(float)AsuraStationEntity.CAPACITY;
            pose.pushPose();pose.translate(.5,.84+Math.sin(time*.08)*.035,.5);pose.mulPose(Axis.YP.rotationDegrees(time*(1+charge*2)));
            crystal(pose,buffers,e.pylonColor(),.14f+.09f*charge,.23f+.09f*charge,.25f+.75f*charge);
            pose.popPose();return;
        }
        var stack=e.displayItem();if(stack.isEmpty())return;
        boolean active=e.ritualProgress()>0;
        float p=e.renderProgress(partial),flash=e.awakeningFlash(partial);
        float rise=active?Math.min(1,p*5):0;
        double height=1.25+rise*.45+Math.sin(time*.09)*.06;
        pose.pushPose();pose.translate(.5,height,.5);
        pose.mulPose(Axis.YP.rotationDegrees(time*(active?5:1.5f)%360));
        pose.scale(.75f,.75f,.75f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,flash>0?LightTexture.FULL_BRIGHT:light,overlay,pose,buffers,e.getLevel(),0);
        pose.popPose();
        if(active){
            var origin=e.getBlockPos();
            for(var transfer:e.renderTransfers()){
                double dx=transfer.pos().getX()-origin.getX(),dz=transfer.pos().getZ()-origin.getZ();
                float strength=.025f+.035f*Math.min(1,transfer.amount()/2500f);
                stream(pose,buffers,dx,dz,height,time,transfer.color(),strength,p);
            }
            ring(pose,buffers,1.15f+.35f*p,1.13f,time*.04f,0x9d61ff,.6f);
        }
        if(flash>0){
            ring(pose,buffers,.45f+(1-flash)*2.0f,(float)height,time*.05f,0xe8d9ff,flash);
            ring(pose,buffers,.25f+(1-flash)*1.4f,1.10f,-time*.05f,0x9d61ff,flash);
        }
        if(!active&&flash<=0)return;
        var lines=new java.util.ArrayList<String>();var colors=new java.util.ArrayList<Integer>();
        for(var rune:RunicInscriptions.runes(stack)){lines.add(rune.id.toUpperCase(java.util.Locale.ROOT));colors.add(rune.element.color());}
        for(var expression:RunicInscriptions.expressions(stack)){lines.add(expression.text());colors.add(expression.energyType().color());}
        for(var recipe:RunicInscriptions.recipes(stack)){lines.add(recipe.text());colors.add(recipe.element().color());}
        var font=Minecraft.getInstance().font;
        // Bounded carousel rather than an unbounded tower of overlapping text.
        int count=Math.min(6,lines.size());
        for(int i=0;i<count;i++){
            int index=(i+(int)(time/40))%lines.size();
            String line=lines.get(index);int window=36;
            int start=line.length()<=window?0:(int)(time/4)%(line.length()-window+1);
            var text=AsuranManuscriptItem.glyphs(line.substring(start,Math.min(line.length(),start+window)));
            pose.pushPose();pose.translate(.5,1.18+i*.19,.5);
            pose.mulPose(Axis.YP.rotationDegrees(time*2+i*60));pose.translate(0,0,.85);
            pose.scale(.012f,-.012f,.012f);
            font.drawInBatch(text,-font.width(text)/2f,0,colors.get(index)|0xff000000,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
    private static void crystal(PoseStack pose,MultiBufferSource buffers,int color,float radius,float height,float intensity){
        var out=buffers.getBuffer(RenderType.lightning());var matrix=pose.last().pose();
        for(int i=0;i<6;i++){
            double a=i*Math.PI/3,b=(i+1)*Math.PI/3;
            float x=(float)Math.cos(a)*radius,z=(float)Math.sin(a)*radius;
            float u=(float)Math.cos(b)*radius,v=(float)Math.sin(b)*radius;
            int alpha=(int)(255*intensity);
            vertex(out,matrix,0,height,0,color,alpha);vertex(out,matrix,x,0,z,color,alpha);vertex(out,matrix,u,0,v,color,alpha);vertex(out,matrix,u,0,v,color,alpha);
            vertex(out,matrix,0,-height,0,color,alpha);vertex(out,matrix,u,0,v,color,alpha);vertex(out,matrix,x,0,z,color,alpha);vertex(out,matrix,x,0,z,color,alpha);
        }
    }
    private static void stream(PoseStack pose,MultiBufferSource buffers,double dx,double dz,double height,float time,int color,float width,float p){
        var out=buffers.getBuffer(RenderType.lightning());var m=pose.last().pose();
        double length=Math.sqrt(dx*dx+dz*dz);if(length<.01)return;
        float nx=(float)(-dz/length),nz=(float)(dx/length);
        for(int i=0;i<24;i++){
            float a=i/24f,b=(i+1)/24f;
            float x1=(float)(.5+dx*(1-a)),z1=(float)(.5+dz*(1-a)),x2=(float)(.5+dx*(1-b)),z2=(float)(.5+dz*(1-b));
            float y1=(float)(.84+(height-.84)*a+Math.sin(a*Math.PI)*.35),y2=(float)(.84+(height-.84)*b+Math.sin(b*Math.PI)*.35);
            int alpha=(int)(90+140*(.5+.5*Math.sin(a*24-time*.40)));
            float w=width*(.65f+.35f*p);
            vertex(out,m,x1+nx*w,y1,z1+nz*w,color,alpha);vertex(out,m,x1-nx*w,y1,z1-nz*w,color,alpha);
            vertex(out,m,x2-nx*w,y2,z2-nz*w,color,alpha);vertex(out,m,x2+nx*w,y2,z2+nz*w,color,alpha);
            vertex(out,m,x1,y1+w,z1,color,alpha);vertex(out,m,x1,y1-w,z1,color,alpha);
            vertex(out,m,x2,y2-w,z2,color,alpha);vertex(out,m,x2,y2+w,z2,color,alpha);
        }
    }
    private static void ring(PoseStack pose,MultiBufferSource buffers,float radius,float y,float rotation,int color,float alpha){
        var out=buffers.getBuffer(RenderType.lightning());var m=pose.last().pose();
        for(int i=0;i<48;i++){
            double a=i*Math.PI/24+rotation,b=(i+1)*Math.PI/24+rotation;
            float x=(float)Math.cos(a),z=(float)Math.sin(a),u=(float)Math.cos(b),v=(float)Math.sin(b);
            int opacity=(int)(alpha*210);
            vertex(out,m,.5f+x*radius,y,.5f+z*radius,color,opacity);vertex(out,m,.5f+x*(radius+.025f),y,.5f+z*(radius+.025f),color,opacity);
            vertex(out,m,.5f+u*(radius+.025f),y,.5f+v*(radius+.025f),color,opacity);vertex(out,m,.5f+u*radius,y,.5f+v*radius,color,opacity);
        }
    }
    private static void vertex(VertexConsumer out,Matrix4f m,float x,float y,float z,int color,int alpha){
        out.vertex(m,x,y,z).color((color>>16)&255,(color>>8)&255,color&255,alpha).endVertex();
    }
}
