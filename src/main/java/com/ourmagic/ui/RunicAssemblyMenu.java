package com.ourmagic.ui;

import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModMenus;
import com.ourmagic.runic.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.LinkedHashMap;

public final class RunicAssemblyMenu extends AbstractContainerMenu {
    public static final int COMPONENTS=15, ASSEMBLE=100;
    private final RunicAssemblyEntity altar;
    private final ContainerLevelAccess access;
    private final DataSlot blueprint=DataSlot.standalone(), state=DataSlot.standalone();
    private final SimpleContainer componentInventory;
    public RunicAssemblyMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,buf.readBlockPos());}
    public RunicAssemblyMenu(int id,Inventory inv,BlockPos pos){
        super(ModMenus.RUNIC_ASSEMBLY.get(),id);
        altar=!inv.player.level().isClientSide&&inv.player.level().getBlockEntity(pos) instanceof RunicAssemblyEntity e?e:null;
        access=ContainerLevelAccess.create(inv.player.level(),pos);
        componentInventory=new SimpleContainer(COMPONENTS){
            @Override public ItemStack getItem(int i){return altar==null?super.getItem(i):altar.component(i);}
            @Override public void setItem(int i,ItemStack stack){if(altar==null)super.setItem(i,stack);else altar.setComponent(i,stack);}
            @Override public ItemStack removeItem(int i,int count){
                if(altar==null)return super.removeItem(i,count);
                if(count<=0||altar.locked())return ItemStack.EMPTY;
                ItemStack s=altar.component(i).copy();ItemStack removed=s.split(count);altar.setComponent(i,s);return removed;
            }
            @Override public void setChanged(){if(altar!=null)altar.syncVisuals();else super.setChanged();}
        };
        if(altar!=null)blueprint.set(altar.blueprint().ordinal());
        addDataSlot(blueprint);addDataSlot(state);
        for(int i=0;i<COMPONENTS;i++){
            final int index=i;
            addSlot(new Slot(componentInventory,i,105+(i%2)*115,34+(i/2)*21){
                @Override public boolean isActive(){return index<kind().slots.size();}
                @Override public boolean mayPlace(ItemStack s){return !locked()&&isActive()&&kind().slots.get(index).accepts(s);}
                @Override public int getMaxStackSize(){return kind()==RunicAssembly.ARROW?64:1;}
                @Override public boolean mayPickup(Player p){return !locked()&&isActive();}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,84+col*18,229+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,84+col*18,287));
    }
    public RunicAssembly kind(){return altar!=null?altar.blueprint():RunicAssembly.values()[Math.max(0,Math.min(RunicAssembly.values().length-1,blueprint.get()))];}
    public boolean locked(){return altar!=null?altar.locked():state.get()!=0;}
    public boolean hasComponents(){for(int i=0;i<COMPONENTS;i++)if(getSlot(i).hasItem())return true;return false;}
    public ItemStack preview(){
        var parts=new LinkedHashMap<String,ItemStack>();
        for(int i=0;i<kind().slots.size();i++)if(getSlot(i).hasItem())parts.put(kind().slots.get(i).name(),getSlot(i).getItem());
        return kind().assemble(parts);
    }
    @Override public void broadcastChanges(){if(altar!=null){blueprint.set(altar.blueprint().ordinal());state.set(altar.locked()?1:0);}super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player p,int id){
        if(altar==null||altar.locked()||!stillValid(p))return false;
        boolean changed;
        if(id==ASSEMBLE)changed=altar.assembleFor(p);
        else if(id>=0&&id<RunicAssembly.values().length&&getCarried().isEmpty())changed=altar.selectBlueprint(RunicAssembly.values()[id]);
        else return false;
        broadcastChanges();
        if(changed&&id==ASSEMBLE&&p instanceof net.minecraft.server.level.ServerPlayer server)server.closeContainer();
        return changed;
    }
    @Override public boolean stillValid(Player p){
        return stillValid(access,p,ModBlocks.RUNIC_ASSEMBLY_ALTAR.get())&&(altar==null||!altar.isRemoved());
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(locked()||index<0||index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.isActive())return ItemStack.EMPTY;
        ItemStack s=slot.getItem(),copy=s.copy();
        if(index<COMPONENTS){if(!moveItemStackTo(s,COMPONENTS,slots.size(),true))return ItemStack.EMPTY;}
        else if(!moveItemStackTo(s,0,kind().slots.size(),false))return ItemStack.EMPTY;
        if(s.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(s.getCount()==copy.getCount())return ItemStack.EMPTY;
        slot.onTake(p,s);return copy;
    }
}
