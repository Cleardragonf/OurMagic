package com.ourmagic.runic;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;

/** Read-only optical inspector. No mana, research, or item mutation. */
public final class AsuranInspectionShard extends Item{
    public AsuranInspectionShard(Properties p){super(p);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var shard=player.getItemInHand(hand);
        var target=player.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
        if(player.isShiftKeyDown()){
            if(level.isClientSide)net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->()->com.ourmagic.client.AsuranInspectionScreen.openWorn());
            return InteractionResultHolder.sidedSuccess(shard,level.isClientSide);
        }
        if(RunicInscriptions.kind(target)==null){
            if(!level.isClientSide)player.displayClientMessage(Component.literal("Hold fused equipment in the other hand, or sneak-use to inspect worn armor"),true);
            return InteractionResultHolder.fail(shard);
        }
        if(level.isClientSide)net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
            ()->()->com.ourmagic.client.AsuranInspectionScreen.open(target.copy()));
        return InteractionResultHolder.sidedSuccess(shard,level.isClientSide);
    }
}
