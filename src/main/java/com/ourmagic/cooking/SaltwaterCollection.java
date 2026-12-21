package com.ourmagic.cooking;

import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModItems;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID)
public final class SaltwaterCollection {
    private SaltwaterCollection() {}
    @SubscribeEvent
    public static void collect(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.BUCKET)) return;
        var player = event.getEntity();
        var level = event.getLevel();
        var start = player.getEyePosition();
        var end = start.add(player.getViewVector(1.0F).scale(5.0));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        var pos = hit.getBlockPos();
        if (!level.getBiome(pos).is(BiomeTags.IS_OCEAN)) return;
        var state = level.getBlockState(pos);
        if (!state.is(net.minecraft.world.level.block.Blocks.WATER) || !state.getFluidState().isSource() || state.getFluidState().getType() != Fluids.WATER) return;
        if (!level.mayInteract(player,pos) || !player.mayUseItemAt(pos,hit.getDirection(),event.getItemStack())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (!player.getAbilities().instabuild && !level.removeBlock(pos,false)) return;
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(event.getItemStack(),player,new ItemStack(ModItems.SALTWATER_BUCKET.get())));
        player.playSound(net.minecraft.sounds.SoundEvents.BUCKET_FILL,1.0F,1.0F);
    }
}
