package com.ourmagic.block;

import com.ourmagic.block.entity.MagicBatteryBlockEntity;
import com.ourmagic.registry.ModItems;
import com.ourmagic.util.PlayerTitles;
import com.ourmagic.util.ConnectedBlockNetworkCache;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class MagicBatteryBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.block();
    public MagicBatteryBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MagicBatteryBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(state.getBlock())) {
            ConnectedBlockNetworkCache.invalidateAround(level, pos, this);
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            ConnectedBlockNetworkCache.invalidateAround(level, pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (tickerLevel, pos, blockState, blockEntity) -> {
            if (blockEntity instanceof MagicBatteryBlockEntity battery) {
                MagicBatteryBlockEntity.serverTick(tickerLevel, pos, blockState, battery);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (player.getItemInHand(hand).is(ModItems.MAGIC_LINKER.get())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            MagicBatteryBlockEntity.getOrCreate(serverLevel, pos).ifPresentOrElse(
                    battery -> PlayerTitles.show(serverPlayer,
                            Component.literal("Magic Battery").withStyle(ChatFormatting.LIGHT_PURPLE),
                            Component.literal(battery.statusLine()).withStyle(ChatFormatting.GRAY)),
                    () -> PlayerTitles.show(serverPlayer,
                            Component.literal("Magic Battery").withStyle(ChatFormatting.RED),
                            Component.literal("No valid battery multiblock found.").withStyle(ChatFormatting.GRAY)));
        }
        return InteractionResult.CONSUME;
    }
}
