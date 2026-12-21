package com.ourmagic.block.entity;
import com.ourmagic.registry.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
public final class FoodDisplayEntity extends BlockEntity {
 private final NonNullList<ItemStack> items=NonNullList.withSize(4,ItemStack.EMPTY);
 public FoodDisplayEntity(BlockPos p,BlockState s){super(ModBlockEntities.FOOD_DISPLAY.get(),p,s);}
 public int capacity(){return getBlockState().is(ModBlocks.SERVING_PLATTER.get())?1:4;}
 public ItemStack item(int i){return items.get(i);}
 private void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
 public boolean insert(ItemStack s){if(s.isEmpty())return false;for(int i=0;i<capacity();i++)if(items.get(i).isEmpty()){items.set(i,s.copyWithCount(1));sync();return true;}return false;}
 public boolean carve(){
  if(capacity()!=4)return false;
  int found=-1;for(int i=0;i<4;i++)if(!items.get(i).isEmpty()){if(found>=0)return false;found=i;}
  if(found<0)return false;
  ItemStack whole=items.get(found);
  boolean pie=whole.is(ModItems.APPLE_PIE.get())||whole.is(ModItems.CHERRY_PIE.get())||whole.is(ModItems.PEAR_PIE.get())||whole.is(ModItems.PEACH_PIE.get());
  boolean cheese=whole.is(ModItems.AGED_CHEESE.get());
  var portion=whole.is(ModItems.WHOLE_ROAST.get())?ModItems.ROAST_PORTION.get():whole.is(ModItems.FEAST_LOAF.get())?ModItems.LOAF_SLICE.get():pie?ModItems.PIE_SLICE.get():cheese?ModItems.CHEESE_WEDGE.get():null;
  if(portion==null)return false;
  for(int i=0;i<4;i++){
   if(cheese&&i==3){items.set(i,ItemStack.EMPTY);continue;}
   ItemStack slice=new ItemStack(portion);if(whole.hasTag())slice.setTag(whole.getTag().copy());
   var source=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(whole.getItem());
   if(source!=null)slice.getOrCreateTag().putString("OurMagicCarvedFrom",source.toString());
   items.set(i,slice);
  }
  sync();return true;
 }
 public ItemStack take(){for(int i=capacity()-1;i>=0;i--)if(!items.get(i).isEmpty()){ItemStack s=items.get(i);items.set(i,ItemStack.EMPTY);sync();return s;}return ItemStack.EMPTY;}
 @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);ContainerHelper.saveAllItems(tag,items);}
 @Override public void load(CompoundTag tag){super.load(tag);items.clear();ContainerHelper.loadAllItems(tag,items);}
 @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
 @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}

