package com.ourmagic.runic;
import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RunicHideDrops {
    @SubscribeEvent public static void drops(LivingDropsEvent event){
        var e=event.getEntity();if(e.level().isClientSide||e.isBaby()||!(event.getSource().getEntity() instanceof Player))return;
        var t=e.getType();
        String id=t==EntityType.POLAR_BEAR?"polar_bear_fur":t==EntityType.WOLF?"wolf_hide":t==EntityType.GOAT?"goat_hide":t==EntityType.HOGLIN?"hoglin_hide":t==EntityType.STRIDER?"strider_hide":null;
        if(id==null||e instanceof net.minecraft.world.entity.TamableAnimal pet&&pet.isTame())return;
        if(e.getRandom().nextFloat()<Math.min(1f,.65f+.1f*event.getLootingLevel()))
            event.getDrops().add(new ItemEntity(e.level(),e.getX(),e.getY(),e.getZ(),new ItemStack(ModItems.RAW_HIDES.get(id).get())));
    }
}
