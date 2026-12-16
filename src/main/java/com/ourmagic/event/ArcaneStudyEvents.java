package com.ourmagic.event;

import com.ourmagic.OurMagic;
import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class ArcaneStudyEvents {
    private ArcaneStudyEvents() {}
    @SubscribeEvent public static void study(PlayerInteractEvent.RightClickBlock event) {
        if(!event.getEntity().isShiftKeyDown() || !event.getItemStack().is(ModItems.GRIMOIRE.get())) return;
        if(!(event.getLevel().getBlockEntity(event.getPos()) instanceof LecternBlockEntity lectern) || !lectern.hasBook()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if(event.getLevel().isClientSide) return;
        int count=GrimoireKnowledge.copy(lectern.getBook(),event.getItemStack());
        event.getEntity().getInventory().setChanged();
        event.getEntity().displayClientMessage(Component.literal(count>0?"Copied "+count+" research entries into this grimoire.":"No new research to copy."),true);
    }
}
