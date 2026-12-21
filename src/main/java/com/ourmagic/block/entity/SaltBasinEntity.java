package com.ourmagic.block.entity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.ourmagic.block.SaltBasinBlock;

public final class SaltBasinEntity extends BlockEntity {
    private int progress;
    private boolean filled;
    public static final int TARGET = 6000;
    public SaltBasinEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SALT_BASIN.get(),pos,state); }
    public boolean fill() { if (filled) return false; filled=true; progress=0; setChanged(); return true; }
    public boolean filled() { return filled; }
    public boolean ready() { return filled && progress>=TARGET; }
    public int progress() { return progress; }
    public boolean harvest() { if (!ready()) return false; filled=false; progress=0; setChanged(); return true; }
    public static void tick(Level level, BlockPos pos, BlockState state, SaltBasinEntity basin) {
        if (basin.filled && !basin.ready() && level.canSeeSky(pos.above()) && !level.isRainingAt(pos.above())) {
            float temp=level.getBiome(pos).value().getBaseTemperature();
            int rate=temp>=1.5F?2:temp<0.3F?(level.getGameTime()%2==0?1:0):1;
            basin.progress=Math.min(TARGET,basin.progress+rate);
            if(rate>0) basin.setChanged();
        }
        int stage=basin.ready()?2:basin.filled?1:0;
        if(state.getValue(SaltBasinBlock.STAGE)!=stage) level.setBlock(pos,state.setValue(SaltBasinBlock.STAGE,stage),3);
    }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putBoolean("Filled",filled); tag.putInt("Progress",progress); }
    @Override public void load(CompoundTag tag) { super.load(tag); filled=tag.getBoolean("Filled"); progress=filled?Math.max(0,Math.min(TARGET,tag.getInt("Progress"))):0; }
}
