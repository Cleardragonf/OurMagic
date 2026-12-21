package com.ourmagic.block;
import java.util.function.Supplier;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class CornCropBlock extends VegetableCropBlock {
    public CornCropBlock(Properties properties, Supplier<Item> seed) { super(properties, seed); }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        syncTop(state, level, pos);
    }
    private void syncTop(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide) return;
        BlockPos above = pos.above();
        if (getAge(state) >= 4 && (level.isEmptyBlock(above) || level.getBlockState(above).is(ModBlocks.CORN_TOP.get()))) {
            BlockState top = ModBlocks.CORN_TOP.get().defaultBlockState().setValue(CornTopBlock.MATURE, isMaxAge(state));
            if (!level.getBlockState(above).equals(top)) level.setBlock(above, top, 3);
        }
    }
    @Override public void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (getAge(state) >= 3 && !level.isEmptyBlock(pos.above()) && !level.getBlockState(pos.above()).is(ModBlocks.CORN_TOP.get())) return;
        super.randomTick(state, level, pos, random);
        BlockState current = level.getBlockState(pos);
        if (current.is(this)) syncTop(current, level, pos);
    }
    @Override public void growCrops(Level level, BlockPos pos, BlockState state) {
        if (!level.isEmptyBlock(pos.above()) && !level.getBlockState(pos.above()).is(ModBlocks.CORN_TOP.get())) return;
        super.growCrops(level, pos, state);
        syncTop(level.getBlockState(pos), level, pos);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && level.getBlockState(pos.above()).is(ModBlocks.CORN_TOP.get())) level.removeBlock(pos.above(), false);
        super.onRemove(state, level, pos, next, moving);
    }
}
