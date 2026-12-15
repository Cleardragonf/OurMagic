package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.network.RitualDrawingPacket;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Fixed client-only camera anchor. Never added to the world or sent to the server. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class ClientRitualDrawing {
    private record View(int expiry,BlockPos center,int radius) {}
    private static final Map<UUID,View> active=new HashMap<>();
    private static CameraType previous;
    private static Entity previousEntity;
    private static ArmorStand anchor;
    private static BlockPos anchorCenter;
    private static int anchorRadius;
    private static ClientLevel lastLevel;
    private static int clock;
    private static boolean previousBob;
    private ClientRitualDrawing() {}

    public static void accept(RitualDrawingPacket packet) {
        Minecraft mc=Minecraft.getInstance();
        if(lastLevel!=mc.level){restore(mc);active.clear();lastLevel=mc.level;}
        if(packet.active()&&packet.radius()>=2&&packet.radius()<=16)
            active.put(packet.player(),new View(clock+35,packet.center(),packet.radius()));
        else active.remove(packet.player());
    }
    private static View localView(Minecraft mc) {
        return mc.player==null?null:active.get(mc.player.getUUID());
    }
    private static void restore(Minecraft mc) {
        if(anchor!=null && mc.getCameraEntity()==anchor) {
            mc.setCameraEntity(previousEntity!=null&&previousEntity.level()==mc.level&&!previousEntity.isRemoved()?previousEntity:mc.player);
        }
        if(previous!=null) {mc.options.setCameraType(previous);mc.options.bobView().set(previousBob);}
        previous=null; previousEntity=null; anchor=null; anchorCenter=null;
    }
    private static void position(Minecraft mc,View view) {
        if(anchor==null||!view.center().equals(anchorCenter)||anchorRadius!=view.radius()) {
            if(anchor==null) {previous=mc.options.getCameraType();previousEntity=mc.getCameraEntity();previousBob=mc.options.bobView().get();}
            anchor=new ArmorStand(EntityType.ARMOR_STAND,mc.level);
            anchor.setInvisible(true);
            anchor.setNoGravity(true);
            anchorCenter=view.center();anchorRadius=view.radius();
            double height=3.6+view.radius()*2.4;
            float pitch=80f;
            double zOffset=height/Math.tan(Math.toRadians(pitch));
            double x=view.center().getX()+.5,y=view.center().getY()+height-anchor.getEyeHeight(),z=view.center().getZ()+.5-zOffset;
            anchor.moveTo(x,y,z,0,pitch);
            anchor.xo=x;anchor.yo=y;anchor.zo=z;
            anchor.xOld=x;anchor.yOld=y;anchor.zOld=z;
            anchor.yRotO=0;anchor.xRotO=pitch;
        }
        mc.options.bobView().set(false);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        if(mc.getCameraEntity()!=anchor)mc.setCameraEntity(anchor);
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getInstance();
        clock++;
        if(lastLevel!=mc.level){restore(mc);active.clear();lastLevel=mc.level;}
        active.values().removeIf(view->view.expiry()<clock);
        View view=localView(mc);
        if(view!=null&&mc.level!=null&&mc.player.isAlive())position(mc,view);
        else if(anchor!=null)restore(mc);
    }
    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        Minecraft mc=Minecraft.getInstance();
        if(event.getEntity()!=mc.player||localView(mc)==null)return;
        var input=event.getInput();
        input.forwardImpulse=0;input.leftImpulse=0;
        input.up=false;input.down=false;input.left=false;input.right=false;input.jumping=false;
    }
    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if(anchor==null || Minecraft.getInstance().getCameraEntity()!=anchor)return;
        event.setYaw(0f);event.setPitch(80f);event.setRoll(0f);
    }
    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if(anchor!=null&&Minecraft.getInstance().getCameraEntity()==anchor)event.setCanceled(true);
    }
    @SubscribeEvent
    public static void pose(RenderPlayerEvent.Pre event) {
        if(active.containsKey(event.getEntity().getUUID()))
            event.getPoseStack().mulPose(Axis.XP.rotationDegrees(22));
    }
}
