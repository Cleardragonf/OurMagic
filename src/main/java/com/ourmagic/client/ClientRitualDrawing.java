package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.network.RitualDrawingPacket;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client visuals only. Heartbeats expire if a player disconnects or leaves range. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class ClientRitualDrawing {
    private static final Map<UUID,Integer> active=new HashMap<>();
    private static CameraType previous;
    private static ClientLevel lastLevel;
    private static int clock;
    private ClientRitualDrawing() {}

    public static void accept(RitualDrawingPacket packet) {
        if(packet.active()) active.put(packet.player(),clock+35);
        else active.remove(packet.player());
    }
    private static boolean local(Minecraft mc) {
        return mc.player!=null && active.containsKey(mc.player.getUUID());
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getInstance();
        clock++;
        if(lastLevel!=mc.level) {
            active.clear(); lastLevel=mc.level;
        }
        active.values().removeIf(expiry->expiry<clock);
        if(local(mc)) {
            if(previous==null) previous=mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if(previous!=null) {
            mc.options.setCameraType(previous); previous=null;
        }
    }
    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        Minecraft mc=Minecraft.getInstance();
        if(event.getEntity()!=mc.player || !local(mc)) return;
        var input=event.getInput();
        input.forwardImpulse=0; input.leftImpulse=0;
        input.up=false; input.down=false; input.left=false; input.right=false; input.jumping=false;
        // Shift remains available for cancellation.
    }
    @SubscribeEvent
    public static void chalkHand(RenderHandEvent event) {
        Minecraft mc=Minecraft.getInstance();
        if(!local(mc)||event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
                ||!event.getItemStack().is(com.ourmagic.registry.ModItems.RUNIC_CHALK.get())) return;
        // Keep the vanilla visible hand, angled toward the inscription surface.
        float stroke=(float)Math.sin((clock+event.getPartialTick())*.55)*.035f;
        event.getPoseStack().translate(0,-.12+stroke,-.08);
        event.getPoseStack().mulPose(Axis.XP.rotationDegrees(18));
    }
    @SubscribeEvent
    public static void pose(RenderPlayerEvent.Pre event) {
        if(!active.containsKey(event.getEntity().getUUID())) return;
        // Prototype forward lean, applied to this render only.
        event.getPoseStack().mulPose(Axis.XP.rotationDegrees(22));
    }
}
