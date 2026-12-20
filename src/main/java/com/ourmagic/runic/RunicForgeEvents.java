package com.ourmagic.runic;
import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RunicForgeEvents {
    private RunicForgeEvents() {}
    @SubscribeEvent
    public static void inspect(PlayerInteractEvent.RightClickBlock event) {
        if(event.getHand()!=InteractionHand.MAIN_HAND
            ||!event.getLevel().getBlockState(event.getPos()).is(ModBlocks.ARCANE_CRUCIBLE.get())) return;
        // Intercept before the non-material early return, on both logical sides.
        if(AsuraConstructionGuide.handle(event.getLevel(),event.getPos(),event.getEntity(),event.getHand(),AsuraConstructionGuide.Kind.CRUCIBLE)){
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
            return;
        }
        // Empty-hand ordinary interaction opens the management menu, even if the structure is incomplete.
        if(event.getItemStack().isEmpty()&&!event.getEntity().isShiftKeyDown()){
            if(event.getEntity() instanceof ServerPlayer player&&event.getLevel().getBlockEntity(event.getPos()) instanceof ArcaneCrucibleEntity crucible){
                crucible.validatedChamber();
                net.minecraftforge.network.NetworkHooks.openScreen(player,new net.minecraft.world.SimpleMenuProvider(
                    (id,inventory,user)->new com.ourmagic.ui.ArcaneCrucibleMenu(id,inventory,event.getPos()),
                    Component.literal("Arcane Crucible")),buf->buf.writeBlockPos(event.getPos()));
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);return;
        }
        boolean fused=RunicRecovery.of(event.getItemStack())!=null;
        boolean loading=fused||MoltenMetals.recipe(event.getItemStack().getItem())!=null;
        var alloy=RunicAlloy.forCatalyst(event.getItemStack().getItem());
        if(!loading&&alloy==null&&!event.getItemStack().isEmpty()) return;
        if(event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer player) {
            var result=RunicForgePattern.validate(level,event.getPos());
            if(level.getBlockEntity(event.getPos()) instanceof ArcaneCrucibleEntity crucible) {
                if(alloy!=null) player.sendSystemMessage(Component.literal(crucible.alloy(alloy,event.getItemStack())));
                else if(fused&&player.isShiftKeyDown()&&event.getItemStack().isDamageableItem())
                    player.sendSystemMessage(Component.literal(crucible.repair(player,event.getItemStack())));
                else if(loading) {
                    if(player.isShiftKeyDown()) {
                        var returned=crucible.removeInput();
                        if(!returned.isEmpty()&&!player.getInventory().add(returned)) player.drop(returned,false);
                    } else {
                        int count=crucible.insert(event.getItemStack());
                        if(count>0) event.getItemStack().shrink(count);
                        player.sendSystemMessage(Component.literal("Loaded "+count+" items"));
                    }
                } else if(player.isShiftKeyDown()) crucible.toggleHeating();
                player.sendSystemMessage(Component.literal(crucible.moltenStatus()));
                player.sendSystemMessage(Component.literal(crucible.status()));
            }
            if(!result.complete()) player.sendSystemMessage(Component.literal("Arcane Crucible: "+result.error()));
            else {
                var c=result.chamber();
                player.sendSystemMessage(Component.literal("Arcane Crucible: "+c.width()+" x "+c.depth()+" x "+c.height()
                    +" | Capacity: "+c.capacityMb()+" mB | Heating cores: "+c.heaters()+" | Stabilizers: "+c.stabilizers()+" | Drains: "+c.drains()));
                if(event.getItemStack().isEmpty())player.sendSystemMessage(Component.literal(AsuraWorkshopIntegration.forgeParentStatus(level,event.getPos(),c)));
                RunicForgeAnimation.start(level,event.getPos());
            }
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
