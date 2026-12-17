package com.ourmagic.runic;
import com.ourmagic.OurMagic;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RunicRepairGuard {
    @SubscribeEvent public static void anvil(AnvilUpdateEvent event){
        if(RunicRecovery.of(event.getLeft())!=null&&!event.getRight().isEmpty())event.setCanceled(true);
    }
}
