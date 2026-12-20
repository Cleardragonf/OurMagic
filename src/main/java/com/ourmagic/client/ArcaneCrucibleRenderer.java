package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ourmagic.runic.ArcaneCrucibleEntity;
import com.ourmagic.runic.MoltenMetals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public final class ArcaneCrucibleRenderer implements BlockEntityRenderer<ArcaneCrucibleEntity> {
    private static final ResourceLocation STILL=new ResourceLocation("minecraft","block/lava_still");
    private static final ResourceLocation FLOW=new ResourceLocation("minecraft","block/lava_flow");
    public ArcaneCrucibleRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public boolean shouldRenderOffScreen(ArcaneCrucibleEntity e) { return true; }
    @Override public int getViewDistance() { return 96; }
    @Override public void render(ArcaneCrucibleEntity e,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay) {
        var c=e.renderChamber();
        if(c==null) return;
        var origin=e.getBlockPos();
        float x=c.min().getX()-origin.getX(), z=c.min().getZ()-origin.getZ();
        float bottom=c.min().getY()-origin.getY()+0.002f;
        float maxY=bottom+c.height()-0.004f;
        float y=bottom;
        float time=e.getLevel()==null?partial:(e.getLevel().getGameTime()%24000)+partial;
        int worldLight=light;
        var atlas=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        var still=atlas.apply(STILL); var flow=atlas.apply(FLOW);
        VertexConsumer out=buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        for(MoltenMetals metal:MoltenMetals.values()) {
            float top=Math.min(maxY,y+e.moltenAmount(metal)/(1000f*c.width()*c.depth()));
            if(top<=y) continue;
            float warmth=Math.max(0f,Math.min(1f,(e.temperature()-ArcaneCrucibleEntity.AMBIENT)/(float)(metal.meltingPoint-ArcaneCrucibleEntity.AMBIENT)));
            float pulse=e.renderHeating()?1f+.035f*(float)Math.sin(time*.12):1f;
            float shade=(.42f+.58f*warmth)*pulse;
            float r=Math.min(1f,((metal.tint>>16)&255)/255f*shade),g=Math.min(1f,((metal.tint>>8)&255)/255f*shade),b=Math.min(1f,(metal.tint&255)/255f*shade);
            int glow=LightTexture.pack(Math.max(LightTexture.block(worldLight),Math.round(15*warmth)),LightTexture.sky(worldLight));
            for(int ix=0;ix<c.width();ix++) for(int iz=0;iz<c.depth();iz++) {
                float x0=x+ix+(ix==0?0.002f:0),x1=x+ix+1-(ix==c.width()-1?0.002f:0);
                float z0=z+iz+(iz==0?0.002f:0),z1=z+iz+1-(iz==c.depth()-1?0.002f:0);
                quad(out,poses.last(),still,r,g,b,overlay,glow,0,1,0,
                    x0,wave(x0,z0,top,y,maxY,time,warmth,x,z,c.width(),c.depth()),z0,
                    x0,wave(x0,z1,top,y,maxY,time,warmth,x,z,c.width(),c.depth()),z1,
                    x1,wave(x1,z1,top,y,maxY,time,warmth,x,z,c.width(),c.depth()),z1,
                    x1,wave(x1,z0,top,y,maxY,time,warmth,x,z,c.width(),c.depth()),z0);
            }
            for(float sy=y;sy<top;sy+=1f) {
                float ey=Math.min(top,sy+1);
                for(int ix=0;ix<c.width();ix++) {
                    float x0=x+ix,x1=x0+1;
                    quad(out,poses.last(),flow,r,g,b,overlay,glow,0,0,-1,x1,sy,z+.002f,x0,sy,z+.002f,x0,ey,z+.002f,x1,ey,z+.002f);
                    quad(out,poses.last(),flow,r,g,b,overlay,glow,0,0,1,x0,sy,z+c.depth()-.002f,x1,sy,z+c.depth()-.002f,x1,ey,z+c.depth()-.002f,x0,ey,z+c.depth()-.002f);
                }
                for(int iz=0;iz<c.depth();iz++) {
                    float z0=z+iz,z1=z0+1;
                    quad(out,poses.last(),flow,r,g,b,overlay,glow,-1,0,0,x+.002f,sy,z0,x+.002f,sy,z1,x+.002f,ey,z1,x+.002f,ey,z0);
                    quad(out,poses.last(),flow,r,g,b,overlay,glow,1,0,0,x+c.width()-.002f,sy,z1,x+c.width()-.002f,sy,z0,x+c.width()-.002f,ey,z0,x+c.width()-.002f,ey,z1);
                }
            }
            y=top;
        }
        renderInputs(e,c,partial,poses,buffers,light,overlay,x,z,bottom,y,time);
    }
    private static void renderInputs(ArcaneCrucibleEntity e,com.ourmagic.runic.RunicForgePattern.Chamber c,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay,float x,float z,float bottom,float surface,float time){
        var items=e.renderInputs();if(items.isEmpty())return;
        int count=items.size();
        for(int i=0;i<count;i++){
            var item=items.get(i);float progress=item.progress()/40f;
            double angle=i*2.399963229728653;
            float radius=count==1?0:Math.min(c.width(),c.depth())*.30f*(float)Math.sqrt((i+.5)/count);
            float px=x+c.width()/2f+(float)Math.cos(angle)*radius,pz=z+c.depth()/2f+(float)Math.sin(angle)*radius;
            float py=Math.min(bottom+c.height()+.1f,Math.max(bottom+.25f,surface+.28f))+.18f*(1-progress)+.045f*(float)Math.sin(time*.12+i);
            float scale=.48f*(1-.72f*progress);
            poses.pushPose();poses.translate(px,py,pz);
            poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees(time*3+i*37));
            poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(15+progress*55));
            poses.scale(scale,scale,scale);
            Minecraft.getInstance().getItemRenderer().renderStatic(item.stack(),net.minecraft.world.item.ItemDisplayContext.GROUND,
                e.renderHeating()?LightTexture.FULL_BRIGHT:light,overlay,poses,buffers,e.getLevel(),item.slot());
            poses.popPose();
        }
    }
    private static float wave(float px,float pz,float top,float bottom,float max,float time,float heat,float x,float z,int width,int depth){
        float edge=Math.min(Math.min(px-x,x+width-px),Math.min(pz-z,z+depth-pz));
        float amplitude=Math.min(.025f,Math.min((top-bottom)*.2f,Math.max(0,max-top)))*heat;
        return top+amplitude*Math.max(0,Math.min(1,edge-.005f))*(float)Math.sin(px*1.7+pz*1.3-time*.16);
    }
    private static void quad(VertexConsumer out,PoseStack.Pose pose,TextureAtlasSprite sprite,float r,float g,float b,int overlay,int glow,float nx,float ny,float nz,float... xyz) {
        float[] u={sprite.getU0(),sprite.getU1(),sprite.getU1(),sprite.getU0()};
        float[] v={sprite.getV1(),sprite.getV1(),sprite.getV0(),sprite.getV0()};
        for(int i=0;i<4;i++) out.vertex(pose.pose(),xyz[i*3],xyz[i*3+1],xyz[i*3+2])
            .color(r,g,b,1f).uv(u[i],v[i]).overlayCoords(overlay).uv2(glow)
            .normal(pose.normal(),nx,ny,nz).endVertex();
    }
}
