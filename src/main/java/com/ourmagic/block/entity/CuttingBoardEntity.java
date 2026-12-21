package com.ourmagic.block.entity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class CuttingBoardEntity extends BlockEntity {
    private ItemStack contents = ItemStack.EMPTY;
    public CuttingBoardEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.CUTTING_BOARD.get(), pos, state); }
    public ItemStack contents() { return contents; }
    public void setContents(ItemStack stack) {
        contents = stack.copy();
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Contents", contents.save(new CompoundTag()));
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        contents = ItemStack.of(tag.getCompound("Contents"));
    }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
