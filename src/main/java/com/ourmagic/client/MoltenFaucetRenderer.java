package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ourmagic.runic.MoltenTransportEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** A world-space stream that exists only while the server reports a real transfer. */
public final class MoltenFaucetRenderer implements BlockEntityRenderer<MoltenTransportEntity> {
    private static final ResourceLocation FLOW=new ResourceLocation("minecraft","block/lava_flow");
    public MoltenFaucetRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MoltenTransportEntity e,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        var metal=e.renderPourMetal();
        if(metal==null||e.getLevel()==null)return;
        var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(FLOW);
        var out=buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        float t=(e.getLevel().getGameTime()%24000)+partial;
        float radius=.052f+.006f*(float)Math.sin(t*.7);
        float a=.5f-radius,b=.5f+radius,top=6f/16f,low=.025f;
        // End at the actual visible casting surface when the receiver is a casting station.
        if(e.getLevel().getBlockEntity(e.getBlockPos().below()) instanceof com.ourmagic.runic.RunicCastingEntity cast
                &&cast.renderCapacity()>0){
            low=cast.renderBasin()?(-1f+3f/16f+10f/16f*Math.min(1f,cast.renderAmount()/(float)cast.renderCapacity())):.025f+.12f*Math.min(1f,cast.renderAmount()/(float)cast.renderCapacity());
        }
        float r=((metal.tint>>16)&255)/255f,g=((metal.tint>>8)&255)/255f,bl=(metal.tint&255)/255f;
        quad(out,poses.last(),sprite,r,g,bl,overlay,0,0,-1,t,a,low,a,b,low,a,b,top,a,a,top,a);
        quad(out,poses.last(),sprite,r,g,bl,overlay,0,0,1,t,b,low,b,a,low,b,a,top,b,b,top,b);
        quad(out,poses.last(),sprite,r,g,bl,overlay,-1,0,0,t,a,low,b,a,low,a,a,top,a,a,top,b);
        quad(out,poses.last(),sprite,r,g,bl,overlay,1,0,0,t,b,low,a,b,low,b,b,top,b,b,top,a);
    }
    private static void quad(VertexConsumer out,PoseStack.Pose pose,TextureAtlasSprite sprite,float r,float g,float b,int overlay,float nx,float ny,float nz,float time,float... xyz){
        float offset=(time%8f)/8f;
        float v0=sprite.getV(offset*8f),v1=sprite.getV(offset*8f+8f);
        float[] u={sprite.getU0(),sprite.getU1(),sprite.getU1(),sprite.getU0()};
        float[] v={v1,v1,v0,v0};
        for(int i=0;i<4;i++)out.vertex(pose.pose(),xyz[i*3],xyz[i*3+1],xyz[i*3+2])
            .color(r,g,b,1f).uv(u[i],v[i]).overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT)
            .normal(pose.normal(),nx,ny,nz).endVertex();
    }
}
