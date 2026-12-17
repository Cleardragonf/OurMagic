package com.ourmagic.block;

import com.ourmagic.block.entity.MagicalChestBlockEntity;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class MagicalChestBlock extends BaseEntityBlock {
    public MagicalChestBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MagicalChestBlockEntity(pos,state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level,pos,state,placer,stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MagicalChestBlockEntity chest && stack.hasTag()) {
            var tag = stack.getTag().getCompound("BlockEntityTag");
            if (tag.hasUUID(MagicalChestBlockEntity.TOKEN)) chest.setPacked(tag.getUUID(MagicalChestBlockEntity.TOKEN), tag.getIntArray(MagicalChestBlockEntity.BOUNDS), tag.getLongArray(MagicalChestBlockEntity.MASK));
        }
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Let casting tools handle use rather than swallowing the wand interaction.
        if (player.getItemInHand(hand).getItem() instanceof com.ourmagic.item.WandItem) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MagicalChestBlockEntity chest)
            player.displayClientMessage(Component.literal(chest.token()==null ? "Empty magical chest. Select a region with Pack, then cast at this chest." : "Packed structure. Cast Unpack at this chest."),true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof MagicalChestBlockEntity chest && chest.token()!=null) {
            ItemStack stack=new ItemStack(ModItems.MAGICAL_CHEST.get());
            var tag=stack.getOrCreateTagElement("BlockEntityTag");
            tag.putUUID(MagicalChestBlockEntity.TOKEN,chest.token());
            tag.putIntArray(MagicalChestBlockEntity.BOUNDS,chest.bounds());
            tag.putLongArray(MagicalChestBlockEntity.MASK,chest.mask());
            Block.popResource(level,pos,stack);
        }
        super.playerWillDestroy(level,pos,state,player);
    }
}
