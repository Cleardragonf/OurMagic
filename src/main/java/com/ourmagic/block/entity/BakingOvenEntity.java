package com.ourmagic.block.entity;
import com.ourmagic.block.BakingOvenBlock;
import com.ourmagic.cooking.BakingBatch;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BakingOvenEntity extends BlockEntity {
    public final BakingBatch batch = new BakingBatch();
    public BakingOvenEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BAKING_OVEN.get(), pos, state);
    }
    public static void tick(Level level, BlockPos pos, BlockState state, BakingOvenEntity oven) {
        if (oven.batch.tick(level,pos)) oven.setChanged();
        boolean lit = oven.batch.active() && oven.batch.fuel() > 0;
        if (state.getValue(BakingOvenBlock.LIT) != lit)
            level.setBlock(pos,state.setValue(BakingOvenBlock.LIT,lit),3);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Batch",batch.save());
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        batch.load(tag.getCompound("Batch"));
    }
}
