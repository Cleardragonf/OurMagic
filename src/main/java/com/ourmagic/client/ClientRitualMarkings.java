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
    public static RitualMarkingsPacket.Entry aimedRitual(){
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.level!=snapshotLevel)return null;
        Vec3 eye=mc.player.getEyePosition();
        var hit=mc.level.clip(new net.minecraft.world.level.ClipContext(eye,eye.add(mc.player.getLookAngle().scale(8)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
        if(hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK||hit.getDirection()!=net.minecraft.core.Direction.UP)return null;
        BlockPos aimed=hit.getBlockPos().above();
        return entries.stream().filter(e->e.progress()<0&&e.center().getY()==aimed.getY()
                &&e.center().distSqr(aimed)<=e.design().radius*e.design().radius)
                .min(java.util.Comparator.comparingDouble(e->e.center().distSqr(aimed))).orElse(null);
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
            renderGateways(pose,buffers,mc.level.getGameTime()+event.getPartialTick());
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
    /** Render the vanilla animated dimensional shader on a circular mesh, without placing blocks. */
    private static void renderGateways(PoseStack pose,net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,double time){
        RenderType portal=RenderType.endPortal();
        VertexConsumer surface=buffers.getBuffer(portal);
        for(var entry:entries){
            if(entry.gatewayStage()<0)continue;
            double stage=Math.min(80,entry.gatewayStage()+Math.max(0,time-received));
            double progress=Math.max(0,Math.min(1,(stage-28)/52));
            if(progress<=0)continue;
            double radius=1.35*Math.sqrt(progress);
            double x=entry.center().getX()+.5,y=entry.center().getY()+.045,z=entry.center().getZ()+.5;
            // Position-only vertex format of the vanilla end portal render type.
            for(int n=0;n<48;n++){
                double a=n*Math.PI/24,b=(n+1)*Math.PI/24,m=(a+b)*.5;
                var matrix=pose.last().pose();
                surface.vertex(matrix,(float)x,(float)y,(float)z).endVertex();
                surface.vertex(matrix,(float)(x+radius*Math.cos(b)),(float)y,(float)(z+radius*Math.sin(b))).endVertex();
                surface.vertex(matrix,(float)(x+radius*Math.cos(m)),(float)y,(float)(z+radius*Math.sin(m))).endVertex();
                surface.vertex(matrix,(float)(x+radius*Math.cos(a)),(float)y,(float)(z+radius*Math.sin(a))).endVertex();
            }
        }
        buffers.endBatch(portal);
        RenderType rim=RenderType.debugQuads();
        VertexConsumer v=buffers.getBuffer(rim);
        for(var entry:entries){
            if(entry.gatewayStage()<0)continue;
            double progress=Math.max(0,Math.min(1,(entry.gatewayStage()+Math.max(0,time-received)-28)/52));
            if(progress<=0)continue;
            double r=1.35*Math.sqrt(progress),x=entry.center().getX()+.5,y=entry.center().getY()+.051,z=entry.center().getZ()+.5;
            for(int n=0;n<64;n++){
                double a=n*Math.PI/32,b=(n+1)*Math.PI/32;
                float pulse=(float)(.5+.5*Math.sin(a*5-time*.13));
                rimVertex(pose,v,x,z,y,r+.045,a,pulse);
                rimVertex(pose,v,x,z,y,r+.045,b,pulse);
                rimVertex(pose,v,x,z,y,Math.max(0,r-.045),b,pulse);
                rimVertex(pose,v,x,z,y,Math.max(0,r-.045),a,pulse);
            }
        }
        buffers.endBatch(rim);
    }
    private static void rimVertex(PoseStack pose,VertexConsumer v,double x,double z,double y,double r,double a,float pulse){
        v.vertex(pose.last().pose(),(float)(x+r*Math.cos(a)),(float)y,(float)(z+r*Math.sin(a)))
                .color(.35f+.35f*pulse,.55f+.4f*pulse,1f,1f).endVertex();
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
