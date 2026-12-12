package com.ourmagic.client;

import com.ourmagic.OurMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Extra guard for living-entity render paths that can use name/outline passes.
 * The main block/entity occlusion is handled by ClientCamouflageState's depth mask.
 */
@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID, value = Dist.CLIENT)
public final class ClientCamouflageVisibility {
    private ClientCamouflageVisibility() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hideLivingInsideCamouflage(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft minecraft = Minecraft.getInstance();
        LivingEntity entity = event.getEntity();
        if (minecraft.level == null || entity == minecraft.getCameraEntity()) {
            return;
        }
        if (ClientCamouflageState.shouldHideFromCamera(entity.getBoundingBox().getCenter())) {
            event.setCanceled(true);
        }
    }
}
