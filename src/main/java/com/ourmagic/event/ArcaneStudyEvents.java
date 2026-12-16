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
    @SubscribeEvent public static void crafted(net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent event) {
        if(event.getEntity().level().isClientSide) return;
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(event.getCrafting().getItem());
        if(id==null || !id.getNamespace().equals("ourmagic") || !id.getPath().endsWith("_talisman")) return;
        String name=id.getPath().substring(0,id.getPath().length()-9);
        if(GrimoireKnowledge.recordTalisman(GrimoireKnowledge.researchBook(event.getEntity()),name)){
            event.getEntity().getInventory().setChanged();
            event.getEntity().displayClientMessage(Component.literal("Talisman recipe recorded in your held grimoire."),true);
        }
    }
    @SubscribeEvent public static void study(PlayerInteractEvent.RightClickBlock event) {
        if(!event.getEntity().isShiftKeyDown()) return;
        // A grimoire on the lectern is the explicit destination for a material experiment.
        if(event.getLevel().getBlockEntity(event.getPos()) instanceof LecternBlockEntity researchDesk
                && researchDesk.getBook().is(ModItems.GRIMOIRE.get()) && !event.getItemStack().isEmpty()
                && !event.getItemStack().is(ModItems.GRIMOIRE.get())
                && !com.ourmagic.magic.ArcaneKnowledgeBook.isKnowledgeBook(event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            if(event.getLevel().isClientSide)return;
            String target=GrimoireKnowledge.target(researchDesk.getBook());
            if(target.isEmpty()){
                event.getEntity().displayClientMessage(Component.literal("Select a research project in this grimoire first."),true);
                return;
            }
            int gained=GrimoireKnowledge.experiment(researchDesk.getBook(),event.getItemStack(),event.getLevel());
            if(gained>0){
                if(!event.getEntity().getAbilities().instabuild)event.getItemStack().shrink(1);
                researchDesk.setChanged();
                event.getLevel().sendBlockUpdated(event.getPos(),researchDesk.getBlockState(),researchDesk.getBlockState(),3);
                event.getEntity().getInventory().setChanged();
            }
            event.getEntity().displayClientMessage(Component.literal((gained>0?"Research advanced: ":"No new resonance: ")+target.replace("spell:","").replace("talisman:","").replace('_',' ').replace("@"," / ")),true);
            return;
        }
        if(!event.getItemStack().is(ModItems.GRIMOIRE.get())) return;
        if(!(event.getLevel().getBlockEntity(event.getPos()) instanceof LecternBlockEntity lectern) || !lectern.hasBook()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if(event.getLevel().isClientSide) return;
        int count=GrimoireKnowledge.copy(lectern.getBook(),event.getItemStack());
        int addresses=com.ourmagic.magic.GrimoireRealms.copy(lectern.getBook(),event.getItemStack());
        event.getEntity().getInventory().setChanged();
        if(addresses>0)event.getEntity().displayClientMessage(Component.literal("Copied "+addresses+" realm or portal addresses."),false);
        event.getEntity().displayClientMessage(Component.literal(count>0?"Copied "+count+" research entries into this grimoire.":"No new research to copy."),true);
    }
}
