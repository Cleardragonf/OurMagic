package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class ArcaneCrucibleBlock extends BaseEntityBlock {
    public ArcaneCrucibleBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcaneCrucibleEntity(pos, state);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if(!state.is(next.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof ArcaneCrucibleEntity crucible) {
            net.minecraft.world.Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),crucible.removeInput());
            net.minecraft.world.Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),crucible.removeCatalyst());
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (l,p,s,e) -> { if (e instanceof ArcaneCrucibleEntity crucible) crucible.tickServer(); };
    }
}
