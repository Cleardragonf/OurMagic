package com.ourmagic.block.entity;

import com.ourmagic.block.StoveBlock;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class StoveEntity extends BlockEntity {
    public static final int MAX_BURN = 24000;
    private int burnTicks;
    public StoveEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.STOVE.get(), pos, state); }
    public int burnTicks() { return burnTicks; }
    public boolean addFuel(int ticks) {
        if (ticks <= 0 || ticks > MAX_BURN - burnTicks) return false;
        burnTicks += ticks;
        setChanged();
        if (level != null && !level.isClientSide && !getBlockState().getValue(StoveBlock.LIT))
            level.setBlock(worldPosition, getBlockState().setValue(StoveBlock.LIT, true), 3);
        return true;
    }
    public static void tick(Level level, BlockPos pos, BlockState state, StoveEntity stove) {
        if (stove.burnTicks > 0) { stove.burnTicks--; stove.setChanged(); }
        boolean lit = stove.burnTicks > 0;
        if (state.getValue(StoveBlock.LIT) != lit) level.setBlock(pos, state.setValue(StoveBlock.LIT, lit), 3);
    }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("BurnTicks", burnTicks); }
    @Override public void load(CompoundTag tag) { super.load(tag); burnTicks = Math.max(0, Math.min(MAX_BURN, tag.getInt("BurnTicks"))); }
}
