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
    private int burnTicks,heatMode;
    private long heatTick = Long.MIN_VALUE;
    private int allocatedHeat;
    public int heatForTick(long tick) {
        if (heatTick != tick) {
            heatTick = tick;
            allocatedHeat = Math.min(burnTicks, com.ourmagic.cooking.KitchenHeatControl.units(heatMode, tick));
        }
        return allocatedHeat;
    }
    public int heatMode(){return heatMode;}
    public String cycleHeat(){heatMode=(heatMode+1)%3;setChanged();return com.ourmagic.cooking.KitchenHeatControl.label(heatMode);}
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
        int heat = stove.heatForTick(level.getGameTime());
        if (heat > 0) { stove.burnTicks = Math.max(0, stove.burnTicks - heat); stove.setChanged(); }
        boolean lit = stove.burnTicks > 0;
        if (state.getValue(StoveBlock.LIT) != lit) level.setBlock(pos, state.setValue(StoveBlock.LIT, lit), 3);
    }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("BurnTicks", burnTicks);tag.putInt("HeatMode",heatMode); }
    @Override public void load(CompoundTag tag) { super.load(tag); burnTicks = Math.max(0, Math.min(MAX_BURN, tag.getInt("BurnTicks")));heatMode=com.ourmagic.cooking.KitchenHeatControl.normalize(tag.getInt("HeatMode")); }
}
