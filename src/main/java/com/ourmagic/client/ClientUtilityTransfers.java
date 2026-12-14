package com.ourmagic.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Axis;
import com.ourmagic.OurMagic;
import com.ourmagic.network.UtilityTransferPacket;
import com.ourmagic.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

/** Render-only animated block copies; no actual entities or client chunk edits. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class ClientUtilityTransfers {
    private static final int FLIGHT_TICKS=32, WAVE_TICKS=24, MAX_TRANSFERS=3;
    private static final int MAX_LIFETIME=FLIGHT_TICKS+WAVE_TICKS;
    private static final List<Transfer> active=new ArrayList<>();
    private static ClientLevel currentLevel;
    private static final MultiBufferSource.BufferSource buffers=MultiBufferSource.immediate(new BufferBuilder(256*1024));
    private ClientUtilityTransfers(){}

    private record Flight(BlockPos origin, BlockState state, float delay, double phase){}
    private static final class Transfer {
        final BlockPos anchor;
        final Vec3 mouth;
        final boolean packing;
        final List<Flight> flights;
        int age;
        Transfer(BlockPos anchor,boolean packing,List<Flight> flights){
            this.anchor=anchor;
            this.mouth=Vec3.atCenterOf(anchor).add(0,.52,0);
            this.packing=packing;
            this.flights=List.copyOf(flights);
        }
    }
    private record Frame(Vec3 pos,float scale,float spin,float tilt){}
    public static void accept(UtilityTransferPacket packet){
        Minecraft mc=Minecraft.getInstance();
        resetLevel(mc.level);
        if(mc.level==null||!mc.level.dimension().location().toString().equals(packet.dimension()))return;
        List<Flight> flights=new ArrayList<>();
        int n=packet.cells().size();
        for(int i=0;i<n;i++){
            var cell=packet.cells().get(i);
            BlockState state=Block.stateById(cell.stateId());
            if(state.isAir())continue;
            float delay=n==1?0:WAVE_TICKS*i/(float)(n-1);
            double phase=((cell.pos().asLong()^(cell.pos().asLong()>>>32))&255L)*Math.PI*2/256.0;
            flights.add(new Flight(cell.pos(),state,delay,phase));
        }
        if(flights.isEmpty())return;
        while(active.size()>=MAX_TRANSFERS)active.remove(0);
        active.add(new Transfer(packet.anchor(),packet.packing(),flights));
    }
    private static void resetLevel(ClientLevel level){
        if(currentLevel!=level){active.clear();currentLevel=level;}
    }
    private static float smooth(float t){return t*t*(3-2*t);}
    private static Frame frame(Transfer transfer,Flight flight,float age){
        float progress=Mth.clamp((age-flight.delay)/FLIGHT_TICKS,0,1);
        // The same curve in opposite directions. It starts and ends centered on
        // the real block, so original stair/slab/facing orientation is preserved.
        float t=transfer.packing?progress:1-progress;
        float travel=smooth(t);
        Vec3 origin=Vec3.atCenterOf(flight.origin);
        Vec3 delta=transfer.mouth.subtract(origin);
        double distance=delta.length();
        double arch=Math.sin(Math.PI*t);
        Vec3 p=origin.lerp(transfer.mouth,travel).add(0,arch*(1.1+Math.min(3.0,distance*.075)),0);
        double horizontal=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        double rx=horizontal>.001?-delta.z/horizontal:1;
        double rz=horizontal>.001?delta.x/horizontal:0;
        double swirl=arch*Math.min(1.0,distance*.10);
        double angle=flight.phase+t*2*Math.PI;
        p=p.add(rx*Math.cos(angle)*swirl,Math.sin(angle)*swirl*.45,rz*Math.cos(angle)*swirl);
        float scale=Mth.lerp(smooth(t),.995F,.10F);
        float spin=(float)(arch*(180*t+Math.sin(flight.phase)*45));
        float tilt=(float)(arch*Math.sin(angle)*26);
        return new Frame(p,scale,spin,tilt);
    }
    private static boolean hidden(Transfer t,Flight f,Vec3 at){
        return ClientCamouflageState.shouldHideFromCamera(t.anchor)
            ||ClientCamouflageState.shouldHideFromCamera(f.origin)
            ||ClientCamouflageState.shouldHideFromCamera(at);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();resetLevel(mc.level);
        if(mc.level==null||mc.isPaused())return;
        for(Transfer t:active){
            t.age++;
            // A pulse at the chest and sparse particles that follow actual
            // moving block models, not a static line drawn in one frame.
            if(t.age%3==0&&!ClientCamouflageState.shouldHideFromCamera(t.anchor)){
                double angle=t.age*.34;
                double radius=.36+.16*Math.sin(t.age*.18);
                Vec3 p=t.mouth.add(Math.cos(angle)*radius,.12,Math.sin(angle)*radius);
                mc.level.addParticle(ModParticles.RUNE_GLYPH.get(),p.x,p.y,p.z,0,.012,0);
            }
            int stride=Math.max(1,(t.flights.size()+23)/24);
            for(int i=t.age%stride;i<t.flights.size();i+=stride){
                Flight f=t.flights.get(i);
                if(t.age<f.delay||t.age>=f.delay+FLIGHT_TICKS)continue;
                Frame now=frame(t,f,t.age),before=frame(t,f,t.age-1);
                if(hidden(t,f,now.pos))continue;
                Vec3 velocity=before.pos.subtract(now.pos).scale(.08);
                mc.level.addParticle(ModParticles.ARCANE_SPARK.get(),now.pos.x,now.pos.y,now.pos.z,velocity.x,velocity.y,velocity.z);
            }
        }
        active.removeIf(t->t.age>=MAX_LIFETIME);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;
        Minecraft mc=Minecraft.getInstance();resetLevel(mc.level);
        if(mc.level==null||active.isEmpty())return;
        Vec3 camera=event.getCamera().getPosition();
        var pose=event.getPoseStack();
        var renderer=mc.getBlockRenderer();
        try{
            for(Transfer t:active){
                float age=t.age+(mc.isPaused()?0:event.getPartialTick());
                for(Flight f:t.flights){
                    float elapsed=age-f.delay;
                    // Packed blocks waiting their turn remain visually at their
                    // source. Unpacked blocks only emerge at their launch time.
                    if(elapsed>=FLIGHT_TICKS||(!t.packing&&elapsed<0))continue;
                    Frame m=frame(t,f,age);
                    if(m.pos.distanceToSqr(camera)>96.0*96.0||hidden(t,f,m.pos))continue;
                    pose.pushPose();
                    try{
                        pose.translate(m.pos.x-camera.x,m.pos.y-camera.y,m.pos.z-camera.z);
                        pose.mulPose(Axis.YP.rotationDegrees(m.spin));
                        pose.mulPose(Axis.XP.rotationDegrees(m.tilt));
                        pose.scale(m.scale,m.scale,m.scale);
                        pose.translate(-.5,-.5,-.5);
                        renderer.renderSingleBlock(f.state,pose,buffers,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                    }finally{pose.popPose();}
                }
            }
        }finally{buffers.endBatch();}
    }
}
