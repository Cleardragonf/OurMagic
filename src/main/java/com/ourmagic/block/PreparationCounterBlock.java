package com.ourmagic.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class PreparationCounterBlock extends Block {
    public PreparationCounterBlock(Properties properties){super(properties);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!level.isClientSide) player.openMenu(new SimpleMenuProvider((id,inventory,p)->new CraftingMenu(id,inventory,ContainerLevelAccess.create(level,pos)){
            @Override public boolean stillValid(Player user){
                return ContainerLevelAccess.create(level,pos).evaluate((world,at)->world.getBlockState(at).is(PreparationCounterBlock.this)&&user.distanceToSqr(at.getX()+0.5,at.getY()+0.5,at.getZ()+0.5)<=64.0,false);
            }
        },Component.translatable("container.ourmagic.preparation_counter")));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
