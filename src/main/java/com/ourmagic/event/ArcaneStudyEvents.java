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
        if(!(event.getLevel().getBlockEntity(event.getPos()) instanceof LecternBlockEntity desk))return;
        var player=event.getEntity();
        var held=event.getItemStack();
        boolean custom=held.is(ModItems.GRIMOIRE.get())||com.ourmagic.magic.ArcaneKnowledgeBook.isKnowledgeBook(held);
        boolean storedCustom=desk.getBook().is(ModItems.GRIMOIRE.get())||com.ourmagic.magic.ArcaneKnowledgeBook.isKnowledgeBook(desk.getBook());
        boolean place=custom&&desk.getBook().isEmpty()&&!player.isShiftKeyDown();
        boolean retrieve=storedCustom&&held.isEmpty()&&player.isShiftKeyDown();
        if(place||retrieve){
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            if(event.getLevel().isClientSide)return;
            if(!player.mayBuild()||!event.getLevel().mayInteract(player,event.getPos()))return;
            if(place){
                desk.setBook(held.split(1));
            }else{
                var stored=desk.getBook().copy();
                desk.setBook(net.minecraft.world.item.ItemStack.EMPTY);
                player.setItemInHand(event.getHand(),stored);
            }
            net.minecraft.world.level.block.LecternBlock.resetBookState(player,event.getLevel(),event.getPos(),desk.getBlockState(),place);
            desk.setChanged();player.getInventory().setChanged();
            event.getLevel().sendBlockUpdated(event.getPos(),desk.getBlockState(),desk.getBlockState(),3);
            return;
        }
        if(storedCustom&&!player.isShiftKeyDown()){
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            if(!event.getLevel().isClientSide)player.displayClientMessage(Component.literal("Sneak with empty hand to retrieve; offer a material or another grimoire to study."),true);
            return;
        }
        if(!player.isShiftKeyDown())return;
        // Copy an address without consuming the original paper.
        if(desk.getBook().is(ModItems.GRIMOIRE.get())&&com.ourmagic.magic.RealmAddressPaper.isAddressPaper(held)){
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            if(event.getLevel().isClientSide||!player.mayBuild()||!event.getLevel().mayInteract(player,event.getPos()))return;
            var address=com.ourmagic.magic.RealmAddressPaper.address(held);
            if(address==null){player.displayClientMessage(Component.literal("Invalid realm address."),true);return;}
            var book=desk.getBook();
            if(com.ourmagic.magic.GrimoireRealms.entries(book).stream().anyMatch(e->e.address().equals(address.toString()))){
                player.displayClientMessage(Component.literal("Realm already recorded."),true);return;
            }
            String name=held.getHoverName().getString();
            if(name.length()>64)name=name.substring(0,64);
            if(com.ourmagic.magic.GrimoireRealms.put(book,address.toString(),name)){
                desk.setChanged();event.getLevel().sendBlockUpdated(event.getPos(),desk.getBlockState(),desk.getBlockState(),3);
                player.displayClientMessage(Component.literal("Realm address copied into grimoire."),true);
            }else player.displayClientMessage(Component.literal("Could not record realm address."),true);
            return;
        }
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
        if(!(event.getLevel().getBlockEntity(event.getPos()) instanceof LecternBlockEntity lectern) || lectern.getBook().isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if(event.getLevel().isClientSide) return;
        int count=GrimoireKnowledge.copy(lectern.getBook(),event.getItemStack());
        int addresses=com.ourmagic.magic.GrimoireRealms.copy(lectern.getBook(),event.getItemStack());
        event.getEntity().getInventory().setChanged();
        if(addresses>0)event.getEntity().displayClientMessage(Component.literal("Copied "+addresses+" realm or portal addresses."),false);
        event.getEntity().displayClientMessage(Component.literal(count+addresses>0?"Copied "+count+" research entries and "+addresses+" destinations.":"No new knowledge to copy."),true);
    }
}
