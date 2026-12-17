package com.ourmagic.runic;

import com.ourmagic.magic.energy.*;
import com.ourmagic.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Persistent pedestal inventory and configurable elemental pylon buffers.
 * Empowerment is intentionally not granted before rune transactions exist.
 */
public final class AsuraStationEntity extends BlockEntity implements MagicEnergyReceiver {
    public static final int CAPACITY=50000;
    private final MagicEnergyStorage energy=new MagicEnergyStorage(CAPACITY);
    private MagicEnergyType element=MagicEnergyType.ARCANE;
    private ItemStack item=ItemStack.EMPTY;
    public AsuraStationEntity(BlockPos p,BlockState s){super(ModBlockEntities.ASURA_STATION.get(),p,s);}
    private boolean pylon(){return getBlockState().is(ModBlocks.ASURA_PYLON.get());}
    @Override public int receiveMagicEnergy(MagicEnergyType type,int amount,boolean simulate){
        if(!(level instanceof ServerLevel)||!pylon()||type!=element)return 0;
        int accepted=energy.receive(type,amount,simulate);
        if(accepted>0&&!simulate)setChanged();
        return accepted;
    }
    public String pylonStatus(boolean cycle){
        if(!pylon())return "Not a pylon";
        if(cycle){
            if(energy.stored(element)>0)return "Empty the current mana buffer before changing element";
            element=MagicEnergyType.values()[(element.ordinal()+1)%MagicEnergyType.values().length];setChanged();
        }
        return "Asura Pylon | "+element.displayName()+" ME "+energy.stored(element)+"/"+CAPACITY;
    }
    public MagicEnergyType element(){return element;}
    public int stored(){return energy.stored(element);}
    public ItemStack take(){var result=item;item=ItemStack.EMPTY;setChanged();return result;}
    public String interact(Player player){
        if(!(level instanceof ServerLevel)||pylon())return "Not an empowerment pedestal";
        var held=player.getMainHandItem();
        if(player.isShiftKeyDown()&&held.isEmpty()&&!item.isEmpty()){
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,take());
            return "Equipment retrieved";
        }
        var validation=AsuraWorkshopPattern.validate(level,worldPosition);
        if(!validation.complete())return "Asura Workshop: "+validation.error();
        if(!held.isEmpty()&&item.isEmpty()){
            RunicAssembly kind=null;
            for(var k:RunicAssembly.values())if(held.is(ModItems.RUNIC_EQUIPMENT.get(k).get())&&k.valid(held)){kind=k;break;}
            if(kind==null||kind==RunicAssembly.BLADE||kind==RunicAssembly.HILT)return "Requires complete fused equipment";
            item=held.copyWithCount(1);held.shrink(1);setChanged();
        }
        var f=validation.formation();
        if(held.isEmpty()&&!item.isEmpty()&&!player.isShiftKeyDown())return empower(f);
        StringBuilder status=new StringBuilder("Asura Workshop | ").append(f.radius()*2+1).append("x").append(f.radius()*2+1)
            .append(" | Equipment: ").append(item.isEmpty()?"none":item.getHoverName().getString());
        for(BlockPos pos:f.pylons())if(level.getBlockEntity(pos) instanceof AsuraStationEntity e)
            status.append(" | ").append(e.element().displayName()).append(": ").append(e.stored());
        return status.append(" | Empty-hand right-click to empower or recharge").toString();
    }
    private String empower(AsuraWorkshopPattern.Formation formation){
        if(!RunicInscriptions.valid(item))return "Equipment needs valid dormant inscriptions";
        var requirements=RunicInscriptions.requirements(item);
        if(requirements.isEmpty())return "Equipment already empowered and fully charged";
        var available=new java.util.EnumMap<MagicEnergyType,Integer>(MagicEnergyType.class);
        var pylons=new java.util.ArrayList<AsuraStationEntity>();
        for(var pos:formation.pylons()){
            if(!(level.getBlockEntity(pos) instanceof AsuraStationEntity e)||!e.pylon())return "Missing pylon";
            pylons.add(e);available.merge(e.element,e.stored(),Integer::sum);
        }
        for(var entry:requirements.entrySet())if(available.getOrDefault(entry.getKey(),0)<entry.getValue())
            return "Insufficient "+entry.getKey().displayName()+" ME: needs "+entry.getValue()+", available "+available.getOrDefault(entry.getKey(),0);
        // Single server-thread transaction: no drain until all elemental totals have been verified.
        for(var entry:requirements.entrySet()){
            int remaining=entry.getValue();
            for(var e:pylons)if(e.element==entry.getKey()&&remaining>0){
                int drained=e.energy.extract(e.element,remaining,false);remaining-=drained;
                if(drained>0)e.setChanged();
            }
        }
        boolean wasAwakened=RunicInscriptions.awakened(item);
        RunicInscriptions.finishEmpowerment(item);setChanged();
        return wasAwakened?"Equipment recharged":"Equipment empowered; rune charge initialized";
    }
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);
        tag.putString("Element",element.serializedName());
        CompoundTag stored=new CompoundTag();energy.save(stored);tag.put("Energy",stored);
        if(!item.isEmpty())tag.put("Equipment",item.save(new CompoundTag()));
    }
    @Override public void load(CompoundTag tag){
        super.load(tag);
        element=MagicEnergyType.ARCANE;
        for(var type:MagicEnergyType.values())if(type.serializedName().equals(tag.getString("Element")))element=type;
        energy.load(tag.getCompound("Energy"));item=ItemStack.of(tag.getCompound("Equipment"));
    }
}
