package com.ourmagic.block;
import com.ourmagic.block.entity.CuttingBoardEntity;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CuttingBoardBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 2, 15, 2, 14);
    public CuttingBoardBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CuttingBoardEntity(pos,state); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    private static ItemStack cut(ItemStack input) {
        if (input.is(Items.APPLE)) return new ItemStack(ModItems.APPLE_SLICES.get(),2);
        if (input.is(Items.CARROT)) return new ItemStack(ModItems.CARROT_SLICES.get(),2);
        if (input.is(Items.BREAD)) return new ItemStack(ModItems.BREAD_SLICES.get(),2);
        if (input.is(Items.POTATO)) return new ItemStack(ModItems.POTATO_SLICES.get(),2);
        if (input.is(Items.BEETROOT)) return new ItemStack(ModItems.BEETROOT_SLICES.get(),2);
        return ItemStack.EMPTY;
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof CuttingBoardEntity board)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (board.contents().isEmpty() && !cut(held).isEmpty()) {
                board.setContents(held.copyWithCount(1));
                if (!player.getAbilities().instabuild) held.shrink(1);
            } else if (held.is(ModItems.KITCHEN_KNIFE.get()) && !cut(board.contents()).isEmpty()) {
                board.setContents(cut(board.contents()));
                if (!player.getAbilities().instabuild) held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                level.playSound(null,pos,SoundEvents.WOOD_HIT,SoundSource.BLOCKS,0.8F,1.2F);
            } else if (held.isEmpty() && !board.contents().isEmpty()) {
                ItemStack result = board.contents().copy();
                board.setContents(ItemStack.EMPTY);
                if (!player.getInventory().add(result)) player.drop(result,false);
            } else player.displayClientMessage(Component.translatable("message.ourmagic.cutting_board.hint"),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof CuttingBoardEntity board) {
            Block.popResource(level,pos,board.contents().copy());
            board.setContents(ItemStack.EMPTY);
        }
        super.onRemove(state,level,pos,replacement,moving);
    }
}
