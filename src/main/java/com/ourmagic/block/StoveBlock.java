package com.ourmagic.block;

import com.ourmagic.block.entity.StoveEntity;
import com.ourmagic.cooking.CookingHeat;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeHooks;

public final class StoveBlock extends Block implements EntityBlock, CookingHeat.Source {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public StoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(LIT,FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite()); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StoveEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.STOVE.get()) return null;
        return (world,pos,blockState,entity) -> StoveEntity.tick(world,pos,blockState,(StoveEntity)entity);
    }
    @Override public boolean suppliesHeat(Level level, BlockPos pos, BlockState state) { return state.getValue(LIT); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof StoveEntity stove)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack held = player.getItemInHand(hand);
            if(held.is(com.ourmagic.registry.ModItems.WOODEN_SPOON.get())){
                player.displayClientMessage(Component.literal("Stove heat: "+stove.cycleHeat()),true);
                return InteractionResult.CONSUME;
            }
            if(state.is(com.ourmagic.registry.ModBlocks.RUNIC_STOVE.get())&&held.is(com.ourmagic.registry.ModItems.CULINARY_FOCUS.get())&&player instanceof net.minecraft.server.level.ServerPlayer sp){
                if(stove.burnTicks()<=StoveEntity.MAX_BURN-400&&com.ourmagic.cooking.CulinaryMagic.spend(sp,8))stove.addFuel(400);
                else player.displayClientMessage(Component.literal("Runic stove: not enough mana or heat storage is full"),true);
                return InteractionResult.CONSUME;
            }
            int burn = ForgeHooks.getBurnTime(held, RecipeType.SMELTING);
            if (burn > 0) {
                if (stove.addFuel(burn)) {
                    if (!player.getAbilities().instabuild) {
                        ItemStack remainder = held.getCraftingRemainingItem();
                        held.shrink(1);
                        if (!remainder.isEmpty() && !player.getInventory().add(remainder)) player.drop(remainder,false);
                    }
                } else player.displayClientMessage(Component.translatable("message.ourmagic.stove.full"),true);
            } else player.displayClientMessage(Component.translatable("message.ourmagic.stove.fuel",(stove.burnTicks()+19)/20),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

