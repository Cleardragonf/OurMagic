package com.ourmagic.block.entity;

import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PantryStorageEntity extends BlockEntity {
    private boolean basinWater;
    public boolean fillBasin(){if(basinWater)return false;basinWater=true;sync();return true;}
    public boolean drainBasin(){if(!basinWater)return false;basinWater=false;sync();return true;}
    private final NonNullList<ItemStack> stored = NonNullList.withSize(12, ItemStack.EMPTY);
    public PantryStorageEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.PANTRY_STORAGE.get(), pos, state); }
    public int slots() { return ((com.ourmagic.block.PantryStorageBlock)getBlockState().getBlock()).shelf() ? 4 : 12; }
    public ItemStack slot(int index) { return stored.get(index); }
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    // The returned count is precisely how many items were accepted. No hidden automation.
    public int insert(ItemStack source, boolean wholeStack) {
        if (source.isEmpty()) return 0;
        int remaining = wholeStack ? source.getCount() : 1;
        int inserted = 0;
        for (int i=0;i<slots() && remaining>0;i++) {
            ItemStack target=stored.get(i);
            if (target.isEmpty() || !ItemStack.isSameItemSameTags(target,source)) continue;
            int moved=Math.min(remaining,Math.min(target.getMaxStackSize(),64)-target.getCount());
            if(moved<=0)continue;
            target.grow(moved);remaining-=moved;inserted+=moved;
        }
        for (int i=0;i<slots() && remaining>0;i++) {
            if (!stored.get(i).isEmpty()) continue;
            int moved=Math.min(remaining,Math.min(source.getMaxStackSize(),64));
            stored.set(i,source.copyWithCount(moved));remaining-=moved;inserted+=moved;
        }
        if(inserted>0)sync();
        return inserted;
    }
    /** Server-side exact extraction after a kitchen plan has been revalidated. */
    public ItemStack extractExact(int index, ItemStack expected, int count) {
        if (level == null || level.isClientSide || index < 0 || index >= slots() || count <= 0) return ItemStack.EMPTY;
        ItemStack current = stored.get(index);
        if (!ItemStack.isSameItemSameTags(current, expected) || current.getCount() < count) return ItemStack.EMPTY;
        ItemStack result = current.split(count);
        if (current.isEmpty()) stored.set(index, ItemStack.EMPTY);
        sync();
        return result;
    }
    public ItemStack take() {
        for(int i=slots()-1;i>=0;i--)if(!stored.get(i).isEmpty()){
            ItemStack result=stored.get(i);
            stored.set(i,ItemStack.EMPTY);sync();return result;
        }
        return ItemStack.EMPTY;
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag,stored);tag.putBoolean("BasinWater",basinWater);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        stored.clear();ContainerHelper.loadAllItems(tag,stored);basinWater=tag.getBoolean("BasinWater");
    }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}

