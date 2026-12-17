package com.ourmagic.runic;

import com.ourmagic.magic.energy.MagicEnergyReceiver;
import com.ourmagic.magic.energy.MagicEnergyStorage;
import com.ourmagic.magic.energy.MagicEnergyType;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Server-authoritative magical heat buffer. No fuel or lava input. */
public final class ArcaneCrucibleEntity extends BlockEntity implements MagicEnergyReceiver {
    public static final int AMBIENT = 20, ENERGY_CAPACITY = 50000;
    private final MagicEnergyStorage energy = new MagicEnergyStorage(ENERGY_CAPACITY);
    private int temperature = AMBIENT;
    private boolean enabled;
    private RunicForgePattern.Validation validation;
    public ArcaneCrucibleEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_CRUCIBLE.get(),pos,state);
    }
    @Override public int receiveMagicEnergy(MagicEnergyType type, int amount, boolean simulate) {
        if (!(level instanceof ServerLevel) || (type != MagicEnergyType.ARCANE && type != MagicEnergyType.FIRE)) return 0;
        int accepted=energy.receive(type,amount,simulate);
        if(accepted>0&&!simulate) setChanged();
        return accepted;
    }
    public void toggleHeating() {
        if (!(level instanceof ServerLevel server)) return;
        validation=RunicForgePattern.validate(server,worldPosition);
        enabled=!enabled&&validation.complete();
        setChanged();
    }
    public String status() {
        return (enabled?"Heating enabled":"Heating disabled")+" | "+temperature+" degrees | Arcane ME "
            +energy.stored(MagicEnergyType.ARCANE)+"/"+ENERGY_CAPACITY+" | Fire ME "
            +energy.stored(MagicEnergyType.FIRE)+"/"+ENERGY_CAPACITY;
    }
    public int temperature() { return temperature; }
    public void tickServer() {
        if (!(level instanceof ServerLevel server)) return;
        if (validation==null || server.getGameTime()%20==0)
            validation=RunicForgePattern.validate(server,worldPosition);
        if (server.getGameTime()%5!=0) return;
        int old=temperature;
        boolean wasEnabled=enabled;
        boolean heated=false;
        if(!validation.complete()) enabled=false;
        if(enabled) {
            var c=validation.chamber();
            int ceiling=Math.min(3500,800+200*c.heaters()+150*c.stabilizers());
            int arcaneCost=1+c.stabilizers()/4;
            int fireCost=40+2*c.volume()+20*c.heaters();
            if(energy.extract(MagicEnergyType.ARCANE,arcaneCost,true)==arcaneCost
                    && energy.extract(MagicEnergyType.FIRE,fireCost,true)==fireCost) {
                energy.extract(MagicEnergyType.ARCANE,arcaneCost,false);
                energy.extract(MagicEnergyType.FIRE,fireCost,false);
                temperature=Math.min(ceiling,temperature+Math.min(40,4*c.heaters()));
                heated=true;
                setChanged();
                if(server.getGameTime()%10==0) {
                    double x=(c.min().getX()+c.max().getX()+1)/2.0;
                    double z=(c.min().getZ()+c.max().getZ()+1)/2.0;
                    server.sendParticles(ParticleTypes.WITCH,x,c.min().getY()+0.25,z,4,
                        c.width()*0.2,0.1,c.depth()*0.2,0.01);
                    server.sendParticles(ParticleTypes.FLAME,x,c.min().getY()+0.4,z,8,
                        c.width()*0.15,0.12,c.depth()*0.15,0.01);
                }
            }
        }
        if(!heated) temperature=Math.max(AMBIENT,temperature-6);
        if(old!=temperature||wasEnabled!=enabled) setChanged();
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        energy.load(tag.getCompound("ArcaneEnergy"));
        temperature=Math.max(AMBIENT,Math.min(3500,tag.getInt("Temperature")));
        enabled=tag.getBoolean("HeatingEnabled");
        validation=null;
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag stored=new CompoundTag();
        energy.save(stored);
        tag.put("ArcaneEnergy",stored);
        tag.putInt("Temperature",temperature);
        tag.putBoolean("HeatingEnabled",enabled);
    }
}
