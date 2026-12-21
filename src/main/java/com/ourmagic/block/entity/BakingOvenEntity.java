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
    public void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    public static void tick(Level level, BlockPos pos, BlockState state, BakingOvenEntity oven) {
        boolean wasActive=oven.batch.active();
        if (oven.batch.tick(level,pos)){oven.setChanged();if(wasActive&&!oven.batch.active())oven.sync();}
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
