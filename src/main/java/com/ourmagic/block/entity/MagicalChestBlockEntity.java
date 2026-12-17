package com.ourmagic.block.entity;

import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.UUID;

public final class MagicalChestBlockEntity extends BlockEntity {
    public static final String TOKEN = "StructureId", BOUNDS = "Bounds", MASK = "Occupied";
    private UUID token;
    private int[] bounds = new int[0];
    private long[] mask = new long[0];
    public MagicalChestBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.MAGICAL_CHEST.get(), pos, state); }
    public UUID token() { return token; }
    public int[] bounds() { return bounds.clone(); }
    public long[] mask() { return mask.clone(); }
    public void setPacked(UUID id, int[] size, long[] occupied) {
        token = id; bounds = size.clone(); mask = occupied.clone(); setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    public void clearPacked() { setPacked(null,new int[0],new long[0]); }
    @Override public void load(CompoundTag tag) {
        super.load(tag); token = tag.hasUUID(TOKEN) ? tag.getUUID(TOKEN) : null; bounds = tag.getIntArray(BOUNDS); mask = tag.getLongArray(MASK);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (token != null) { tag.putUUID(TOKEN,token); tag.putIntArray(BOUNDS,bounds); tag.putLongArray(MASK,mask); }
    }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
