package com.ourmagic.block;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CuttingBoardBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 2, 15, 2, 14);

    public CuttingBoardBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Handle only the main-hand callback, regardless of which hand holds the knife.
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        InteractionHand knifeHand = player.getMainHandItem().is(ModItems.KITCHEN_KNIFE.get()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        InteractionHand foodHand = knifeHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack knife = player.getItemInHand(knifeHand);
        ItemStack food = player.getItemInHand(foodHand);
        if (!knife.is(ModItems.KITCHEN_KNIFE.get()) || !food.is(Items.APPLE)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.ourmagic.cutting_board.hint"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) {
                food.shrink(1);
                knife.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(knifeHand));
            }
            ItemStack result = new ItemStack(ModItems.APPLE_SLICES.get(), 2);
            if (!player.getInventory().add(result)) player.drop(result, false);
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
