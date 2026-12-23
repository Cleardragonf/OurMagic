package com.ourmagic.block.entity;
import com.ourmagic.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class HerbDryingRackEntity extends BlockEntity {
    public static final int DRYING_TICKS=600;
    private ItemStack contents=ItemStack.EMPTY;
    private int progress;
    public HerbDryingRackEntity(BlockPos p,BlockState s){super(ModBlockEntities.HERB_DRYING_RACK.get(),p,s);}
    public ItemStack contents(){return contents;}
    public int percent(){return progress*100/DRYING_TICKS;}
    private static boolean isDried(ItemStack s){return s.is(ModItems.DRIED_APPLE.get())||s.is(ModItems.DRIED_BERRIES.get())||s.is(ModItems.DRIED_BASIL.get())||s.is(ModItems.DRIED_ROSEMARY.get())||s.is(ModItems.DRIED_MINT.get())||s.is(ModItems.DRIED_CHILI_PEPPER.get())||s.is(ModItems.DRIED_GARLIC.get())||s.is(ModItems.DRIED_GINGER.get());}
    public static Item driedFor(ItemStack s){
        if(s.is(ModItems.APPLE_SLICES.get()))return ModItems.DRIED_APPLE.get();
        if(s.is(Items.SWEET_BERRIES))return ModItems.DRIED_BERRIES.get();
        if(s.is(ModItems.BASIL.get())||s.is(ModItems.CHOPPED_BASIL.get()))return ModItems.DRIED_BASIL.get();
        if(s.is(ModItems.ROSEMARY.get())||s.is(ModItems.CHOPPED_ROSEMARY.get()))return ModItems.DRIED_ROSEMARY.get();
        if(s.is(ModItems.MINT.get())||s.is(ModItems.CHOPPED_MINT.get()))return ModItems.DRIED_MINT.get();
        if(s.is(ModItems.CHILI_PEPPER.get())||s.is(ModItems.CHOPPED_CHILI_PEPPER.get()))return ModItems.DRIED_CHILI_PEPPER.get();
        if(s.is(ModItems.GARLIC.get())||s.is(ModItems.CHOPPED_GARLIC.get()))return ModItems.DRIED_GARLIC.get();
        if(s.is(ModItems.GINGER.get())||s.is(ModItems.CHOPPED_GINGER.get()))return ModItems.DRIED_GINGER.get();
        return null;
    }
    private void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    public boolean insert(ItemStack stack){if(!contents.isEmpty()||driedFor(stack)==null)return false;contents=stack.copyWithCount(1);progress=0;sync();return true;}
    public ItemStack take(){if(contents.isEmpty())return ItemStack.EMPTY;Item dried=driedFor(contents);ItemStack out=progress>=DRYING_TICKS&&dried!=null?new ItemStack(dried):contents.copy();contents=ItemStack.EMPTY;progress=0;sync();return out;}
    public static void tick(Level l,BlockPos p,BlockState s,HerbDryingRackEntity rack){if(rack.contents.isEmpty()||rack.progress>=DRYING_TICKS)return;rack.progress++;if(rack.progress==DRYING_TICKS){Item dried=driedFor(rack.contents);if(dried!=null)rack.contents=new ItemStack(dried);}if(rack.progress%40==0||rack.progress==DRYING_TICKS)rack.sync();else rack.setChanged();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.put("Herb",contents.save(new CompoundTag()));tag.putInt("Progress",progress);}
    @Override public void load(CompoundTag tag){super.load(tag);contents=ItemStack.of(tag.getCompound("Herb"));if(driedFor(contents)==null&&!isDried(contents))contents=ItemStack.EMPTY;progress=contents.isEmpty()?0:isDried(contents)?DRYING_TICKS:Math.max(0,Math.min(DRYING_TICKS,tag.getInt("Progress")));if(progress==DRYING_TICKS&&driedFor(contents)!=null)contents=new ItemStack(driedFor(contents));}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
