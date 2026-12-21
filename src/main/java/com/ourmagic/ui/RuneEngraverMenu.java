package com.ourmagic.ui;
import com.ourmagic.runic.*;
import com.ourmagic.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
public final class RuneEngraverMenu extends AbstractContainerMenu {
 public final BlockPos pos;
 private final ContainerLevelAccess access;
 private final int[] data=new int[3];
 private final RuneEngraverEntity entity;
 public RuneEngraverMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,buf.readBlockPos());}
 public RuneEngraverMenu(int id,Inventory inv,BlockPos pos){
  super(ModMenus.RUNE_ENGRAVER.get(),id);this.pos=pos;
  access=ContainerLevelAccess.create(inv.player.level(),pos);
  entity=inv.player.level().getBlockEntity(pos) instanceof RuneEngraverEntity e?e:null;
  for(int i=0;i<data.length;i++)addDataSlot(DataSlot.shared(data,i));
  addSlot(new Slot(inv,40,196,31));
  for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,29+c*18,133+r*18));
  for(int c=0;c<9;c++)addSlot(new Slot(inv,c,29+c*18,191));
 }
 public int state(){return data[0];}public int progress(){return data[1];}public int tier(){return data[2];}
 @Override public void broadcastChanges(){
  if(entity!=null&&entity.getLevel()!=null&&!entity.getLevel().isClientSide){
   data[0]=entity.active()?1:entity.occupied()?2:0;data[1]=(int)(entity.progress(0)*100);
   var result=RunicScriptoriumPattern.validate(entity.getLevel(),pos);data[2]=result.complete()?result.study().tier():0;
  }super.broadcastChanges();
 }
 @Override public boolean stillValid(Player p){return stillValid(access,p,ModBlocks.RUNE_ENGRAVER.get());}
 @Override public ItemStack quickMoveStack(Player p,int index){return ItemStack.EMPTY;}
 @Override public boolean clickMenuButton(Player p,int id){
  if(!stillValid(p)||p.isSpectator()||p.level().isClientSide||entity==null||entity.isRemoved())return false;
  if(id==2){entity.collect(p);return true;}
  if(id!=0&&id!=1)return false;
  if(entity.occupied()||!(p.level().getBlockState(pos).getBlock() instanceof RuneEngraverBlock block))return false;
  block.operate(p.level().getBlockState(pos),p.level(),pos,p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false),id==1);
  broadcastChanges();return true;
 }
}
