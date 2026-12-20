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

/** Expandable persistent input inventory and one catalyst slot, shared by every viewer. */
public final class ArcaneCrucibleMenu extends AbstractContainerMenu {
    public static final int HEAT=1,ALLOY=2,PREV=3,NEXT=4,PAGE_SIZE=24,INPUTS=ArcaneCrucibleEntity.MAX_INPUTS,CATALYST=INPUTS;
    private static final int TEMP=0,MAX=1,PROGRESS=2,ENABLED=3,ARCANE=4,FIRE=5,CAPACITY=6,WIDTH=7,DEPTH=8,HEIGHT=9,HEATERS=10,STABILIZERS=11,DRAINS=12,METALS=13;
    private static final int LIMIT=METALS+MoltenMetals.values().length,ACCESSIBLE=LIMIT+1,PAGE=LIMIT+2,FIRE_RATE=LIMIT+3,SLOT_PROGRESS=LIMIT+4;
    private static final int VALUES=SLOT_PROGRESS+PAGE_SIZE;
    private int serverPage;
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
        var inventory=new SimpleContainer(INPUTS+1){
            @Override public ItemStack getItem(int i){return crucible==null?super.getItem(i):crucible.menuItem(i);}
            @Override public void setItem(int i,ItemStack s){if(crucible==null)super.setItem(i,s);else crucible.setMenuItem(i,s);}
            @Override public ItemStack removeItem(int i,int n){
                if(crucible==null)return super.removeItem(i,n);
                var remaining=crucible.menuItem(i).copy();var removed=remaining.split(n);crucible.setMenuItem(i,remaining);return removed;
            }
            @Override public void setChanged(){if(crucible==null)super.setChanged();else crucible.menuInventoryChanged();}
        };
        for(int i=0;i<INPUTS;i++){
            final int index=i,local=i%PAGE_SIZE;
            addSlot(new Slot(inventory,i,12+(local%4)*22,48+(local/4)*22){
                @Override public boolean isActive(){return index/PAGE_SIZE==page()&&index<accessible();}
                @Override public boolean mayPlace(ItemStack stack){return isActive()&&index<limit()&&ArcaneCrucibleEntity.acceptsMenuItem(index,stack);}
                @Override public boolean mayPickup(Player player){return isActive();}
            });
        }
        addSlot(new Slot(inventory,CATALYST,116,126){
            @Override public boolean mayPlace(ItemStack stack){return ArcaneCrucibleEntity.acceptsMenuItem(CATALYST,stack);}
        });
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,106+col*18,229+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,106+col*18,287));
        refresh();
    }
    private void put(int index,int value){synced[index*2]=value&65535;synced[index*2+1]=(value>>>16)&65535;}
    private int read(int index){return (synced[index*2]&65535)|((synced[index*2+1]&65535)<<16);}
    private void refresh(){
        if(crucible==null)return;
        var c=crucible.menuChamber();
        put(TEMP,crucible.temperature());put(MAX,crucible.maxTemperature());put(PROGRESS,0);put(ENABLED,crucible.heatingEnabled()?1:0);
        put(ARCANE,crucible.storedEnergy(MagicEnergyType.ARCANE));put(FIRE,crucible.storedEnergy(MagicEnergyType.FIRE));
        put(CAPACITY,c==null?0:c.capacityMb());put(WIDTH,c==null?0:c.width());put(DEPTH,c==null?0:c.depth());put(HEIGHT,c==null?0:c.height());
        put(HEATERS,c==null?0:c.heaters());put(STABILIZERS,c==null?0:c.stabilizers());put(DRAINS,c==null?0:c.drains());
        for(var m:MoltenMetals.values())put(METALS+m.ordinal(),crucible.moltenAmount(m));
        put(LIMIT,crucible.inputLimit());put(ACCESSIBLE,crucible.accessibleInputs());
        serverPage=Math.min(serverPage,Math.max(0,(crucible.accessibleInputs()-1)/PAGE_SIZE));put(PAGE,serverPage);
        put(FIRE_RATE,c==null?0:RunicThermalBalance.firePerCycle(c,false,1)*4);
        for(int i=0;i<PAGE_SIZE;i++){int index=serverPage*PAGE_SIZE+i;put(SLOT_PROGRESS+i,index<INPUTS?crucible.meltProgress(index):0);}
    }
    public int temperature(){return read(TEMP);}public int maxTemperature(){return read(MAX);}
    public int progress(int local){return read(SLOT_PROGRESS+local);}
    public int limit(){return crucible!=null?crucible.inputLimit():read(LIMIT);}
    public int accessible(){return crucible!=null?crucible.accessibleInputs():read(ACCESSIBLE);}
    public int page(){return crucible!=null?serverPage:read(PAGE);}
    public int pages(){return Math.max(1,(accessible()+PAGE_SIZE-1)/PAGE_SIZE);}
    public int baseFireRate(){return read(FIRE_RATE);}public boolean enabled(){return read(ENABLED)!=0;}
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
        else if((id==PREV||id==NEXT)&&getCarried().isEmpty())serverPage=Math.max(0,Math.min(pages()-1,serverPage+(id==NEXT?1:-1)));
        else return false;
        broadcastChanges();return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(!stillValid(p)||index<0||index>=slots.size())return ItemStack.EMPTY;
        var slot=slots.get(index);if(!slot.hasItem()||!slot.isActive()||!slot.mayPickup(p))return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();
        if(index<=CATALYST){if(!moveItemStackTo(stack,CATALYST+1,slots.size(),true))return ItemStack.EMPTY;}
        else if(ArcaneCrucibleEntity.acceptsMenuItem(0,stack)){int start=page()*PAGE_SIZE,end=Math.min(limit(),start+PAGE_SIZE);if(end<=start||!moveItemStackTo(stack,start,end,false))return ItemStack.EMPTY;}
        else if(ArcaneCrucibleEntity.acceptsMenuItem(CATALYST,stack)){if(!moveItemStackTo(stack,CATALYST,CATALYST+1,false))return ItemStack.EMPTY;}
        else return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(stack.getCount()==original.getCount())return ItemStack.EMPTY;
        slot.onTake(p,stack);return original;
    }
}
