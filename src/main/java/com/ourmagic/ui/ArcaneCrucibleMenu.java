package com.ourmagic.ui;

import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModMenus;
import com.ourmagic.runic.*;
import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** One persistent smelting queue and one catalyst slot, shared by every viewer. */
public final class ArcaneCrucibleMenu extends AbstractContainerMenu {
    public static final int HEAT=1,ALLOY=2;
    private static final int TEMP=0,MAX=1,PROGRESS=2,ENABLED=3,ARCANE=4,FIRE=5,CAPACITY=6,WIDTH=7,DEPTH=8,HEIGHT=9,HEATERS=10,STABILIZERS=11,DRAINS=12,METALS=13;
    private static final int VALUES=METALS+MoltenMetals.values().length;
    private final int[] synced=new int[VALUES*2];
    private final ArcaneCrucibleEntity crucible;
    private final ContainerLevelAccess access;
    public ArcaneCrucibleMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,buf.readBlockPos());}
    public ArcaneCrucibleMenu(int id,Inventory inv,BlockPos pos){
        super(ModMenus.ARCANE_CRUCIBLE.get(),id);
        crucible=!inv.player.level().isClientSide&&inv.player.level().getBlockEntity(pos) instanceof ArcaneCrucibleEntity e?e:null;
        access=ContainerLevelAccess.create(inv.player.level(),pos);
        // Vanilla menu packets carry signed shorts; split full integer counters into two words.
        for(int i=0;i<synced.length;i++)addDataSlot(DataSlot.shared(synced,i));
        var inventory=new SimpleContainer(2){
            @Override public ItemStack getItem(int i){return crucible==null?super.getItem(i):crucible.menuItem(i);}
            @Override public void setItem(int i,ItemStack s){if(crucible==null)super.setItem(i,s);else crucible.setMenuItem(i,s);}
            @Override public ItemStack removeItem(int i,int n){
                if(crucible==null)return super.removeItem(i,n);
                var remaining=crucible.menuItem(i).copy();var removed=remaining.split(n);crucible.setMenuItem(i,remaining);return removed;
            }
            @Override public void setChanged(){if(crucible==null)super.setChanged();else crucible.menuInventoryChanged();}
        };
        for(int i=0;i<2;i++){
            final int index=i;
            addSlot(new Slot(inventory,i,18,i==0?48:113){
                @Override public boolean mayPlace(ItemStack stack){return ArcaneCrucibleEntity.acceptsMenuItem(index,stack);}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,74+col*18,217+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,74+col*18,275));
        refresh();
    }
    private void put(int index,int value){synced[index*2]=value&65535;synced[index*2+1]=(value>>>16)&65535;}
    private int read(int index){return (synced[index*2]&65535)|((synced[index*2+1]&65535)<<16);}
    private void refresh(){
        if(crucible==null)return;
        var c=crucible.menuChamber();
        put(TEMP,crucible.temperature());put(MAX,crucible.maxTemperature());put(PROGRESS,crucible.meltProgress());put(ENABLED,crucible.heatingEnabled()?1:0);
        put(ARCANE,crucible.storedEnergy(MagicEnergyType.ARCANE));put(FIRE,crucible.storedEnergy(MagicEnergyType.FIRE));
        put(CAPACITY,c==null?0:c.capacityMb());put(WIDTH,c==null?0:c.width());put(DEPTH,c==null?0:c.depth());put(HEIGHT,c==null?0:c.height());
        put(HEATERS,c==null?0:c.heaters());put(STABILIZERS,c==null?0:c.stabilizers());put(DRAINS,c==null?0:c.drains());
        for(var m:MoltenMetals.values())put(METALS+m.ordinal(),crucible.moltenAmount(m));
    }
    public int temperature(){return read(TEMP);}public int maxTemperature(){return read(MAX);}
    public int progress(){return read(PROGRESS);}public boolean enabled(){return read(ENABLED)!=0;}
    public int arcane(){return read(ARCANE);}public int fire(){return read(FIRE);}public int capacity(){return read(CAPACITY);}
    public int width(){return read(WIDTH);}public int depth(){return read(DEPTH);}public int height(){return read(HEIGHT);}
    public int heaters(){return read(HEATERS);}public int stabilizers(){return read(STABILIZERS);}public int drains(){return read(DRAINS);}
    public int molten(MoltenMetals m){return read(METALS+m.ordinal());}
    public int total(){int n=0;for(var m:MoltenMetals.values())n+=molten(m);return n;}
    @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
    @Override public boolean stillValid(Player p){return stillValid(access,p,ModBlocks.ARCANE_CRUCIBLE.get())&&(crucible==null||!crucible.isRemoved());}
    @Override public boolean clickMenuButton(Player p,int id){
        if(crucible==null||!stillValid(p)||p.isSpectator())return false;
        if(id==HEAT)crucible.toggleHeating();
        else if(id==ALLOY)p.displayClientMessage(Component.literal(crucible.alloyFromMenu()),true);
        else return false;
        broadcastChanges();return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;
        var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();
        if(index<2){if(!moveItemStackTo(stack,2,slots.size(),true))return ItemStack.EMPTY;}
        else if(ArcaneCrucibleEntity.acceptsMenuItem(0,stack)){if(!moveItemStackTo(stack,0,1,false))return ItemStack.EMPTY;}
        else if(ArcaneCrucibleEntity.acceptsMenuItem(1,stack)){if(!moveItemStackTo(stack,1,2,false))return ItemStack.EMPTY;}
        else return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(stack.getCount()==original.getCount())return ItemStack.EMPTY;
        slot.onTake(p,stack);return original;
    }
}
