package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.magic.ritual.RitualDesign;
import com.ourmagic.magic.ritual.RitualLayout;
import com.ourmagic.magic.ritual.RitualPortalGeometry;
import com.ourmagic.network.RitualMarkingsPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Thin, non-emissive floor ribbons. No physical blocks are placed by rendering. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class ClientRitualMarkings {
    private static final Map<RitualDesign,List<RitualLayout.Step>> PATHS=new EnumMap<>(RitualDesign.class);
    private static List<RitualMarkingsPacket.Entry> entries=List.of();
    private static ClientLevel snapshotLevel;
    private static long received;
    private ClientRitualMarkings() {}

    public static void accept(RitualMarkingsPacket packet) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || !mc.level.dimension().location().toString().equals(packet.dimension())) return;
        snapshotLevel=mc.level; received=mc.level.getGameTime(); entries=packet.entries();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        ClientLevel level=Minecraft.getInstance().level;
        if(level!=snapshotLevel || level==null || level.getGameTime()-received>40) {
            entries=List.of(); snapshotLevel=null;
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || entries.isEmpty()) return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || mc.level!=snapshotLevel) return;
        Vec3 camera=event.getCamera().getPosition();
        PoseStack pose=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();
        RenderType type=RenderType.debugQuads();
        VertexConsumer vertices=buffers.getBuffer(type);
        pose.pushPose();
        pose.translate(-camera.x,-camera.y,-camera.z);
        try {
            for(var entry:entries) {
                List<RitualLayout.Step> path=PATHS.computeIfAbsent(entry.design(),d->d.layout().path());
                int end=entry.progress()<0?path.size():Math.min(entry.progress(),path.size());
                BlockPos center=entry.center();
                for(int i=1;i<end;i++) {
                    var a=path.get(i-1); var b=path.get(i);
                    if(!b.mark()) continue;
                    double x=center.getX()+.5+b.x(), z=center.getZ()+.5+b.z();
                    BlockPos pos=BlockPos.containing(x,center.getY(),z);
                    if(!mc.level.hasChunkAt(pos) || !mc.level.getFluidState(pos).isEmpty()) continue;
                    float light=.35f+.65f*mc.level.getMaxLocalRawBrightness(pos)/15f;
                    ribbon(pose,vertices,center,a,b,light,entry.progress(),mc.level.getGameTime());
                }
            }
            buffers.endBatch(type);
            // The vanilla End portal shader supplies an animated, opaque starfield without
            // placing a vanilla portal block (which would send travelers to the End).
            RenderType portalType=RenderType.endPortal();
            for(var entry:entries){
                if(entry.progress()!=-4)continue;
                BlockPos center=entry.center();
                if(!mc.level.hasChunkAt(center))continue;
                drawPortal(pose,buffers.getBuffer(portalType),center);
            }
            buffers.endBatch(portalType);
            for(var entry:entries) {
                if(entry.progress()>=0) continue;
                var points=entry.design().layout().offerings();
                for(int i=0;i<entry.offerings().size();i++) {
                    var offering=entry.offerings().get(i);
                    if(offering.count()==0||offering.itemId()<0) continue;
                    var stack=new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(offering.itemId()));
                    var point=points.get(i);
                    double x=entry.center().getX()+.5+point.x(),z=entry.center().getZ()+.5+point.z();
                    BlockPos pos=BlockPos.containing(x,entry.center().getY(),z);
                    if(!mc.level.hasChunkAt(pos)) continue;
                    pose.pushPose();
                    try {
                        pose.translate(x,entry.center().getY()+.18,z);
                        pose.mulPose(Axis.XP.rotationDegrees(90));
                        pose.scale(.65f,.65f,.65f);
                        mc.getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,
                                LevelRenderer.getLightColor(mc.level,pos),OverlayTexture.NO_OVERLAY,pose,buffers,mc.level,i);
                    } finally { pose.popPose(); }
                    if(camera.distanceToSqr(x,entry.center().getY(),z)<256) {
                        pose.pushPose();
                        try {
                            pose.translate(x,entry.center().getY()+.65,z);
                            pose.mulPose(event.getCamera().rotation());
                            pose.scale(-.025f,-.025f,.025f);
                            String label=Integer.toString(offering.count());
                            mc.font.drawInBatch(label,-mc.font.width(label)/2f,0,0xFFFFFF,false,
                                    pose.last().pose(),buffers,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0x70000000,0xF000F0);
                        } finally {pose.popPose();}
                    }
                }
            }
            buffers.endBatch();
        } finally { pose.popPose(); }
    }
    private static void drawPortal(PoseStack pose,VertexConsumer vertices,BlockPos center){
        float x=(float)(center.getX()+.5),z=(float)(center.getZ()+.5);
        float y=(float)(center.getY()+RitualPortalGeometry.SURFACE_Y);
        float r=(float)RitualPortalGeometry.HALF_WIDTH;
        var matrix=pose.last().pose();
        // Top face, wound like the vanilla End portal renderer.
        vertices.vertex(matrix,x-r,y,z+r).endVertex();
        vertices.vertex(matrix,x+r,y,z+r).endVertex();
        vertices.vertex(matrix,x+r,y,z-r).endVertex();
        vertices.vertex(matrix,x-r,y,z-r).endVertex();
    }
    private static void ribbon(PoseStack pose,VertexConsumer vertices,BlockPos center,
                               RitualLayout.Step a,RitualLayout.Step b,float light,int phase,long time) {
        double dx=b.x()-a.x(), dz=b.z()-a.z(), length=Math.hypot(dx,dz);
        if(length<.00001) return;
        double nx=-dz/length*.036,nz=dx/length*.036;
        double ax=center.getX()+.5+a.x(),az=center.getZ()+.5+a.z();
        double bx=center.getX()+.5+b.x(),bz=center.getZ()+.5+b.z();
        double y=center.getY()+.012;
        vertex(pose,vertices,ax+nx,y,az+nz,light,phase,time);
        vertex(pose,vertices,bx+nx,y,bz+nz,light,phase,time);
        vertex(pose,vertices,bx-nx,y,bz-nz,light,phase,time);
        vertex(pose,vertices,ax-nx,y,az-nz,light,phase,time);
    }
    private static void vertex(PoseStack pose,VertexConsumer vertices,double x,double y,double z,float light,int phase,long time) {
        float pulse=.72f+.28f*(float)Math.sin(time*.25);
        float r=phase==-4?.60f*pulse:phase==-3?.12f:phase==-2?.65f*pulse:.88f*light;
        float g=phase==-4?.24f*pulse:phase==-3?1f:phase==-2?.35f*pulse:.86f*light;
        float b=phase==-4?1f:phase==-3?.28f:phase==-2?1f:.80f*light;
        vertices.vertex(pose.last().pose(),(float)x,(float)y,(float)z).color(r,g,b,.94f).endVertex();
    }
}
