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
    private net.minecraft.world.item.ItemStack input=net.minecraft.world.item.ItemStack.EMPTY;
    private int progress;
    private net.minecraft.world.item.ItemStack catalyst=net.minecraft.world.item.ItemStack.EMPTY;
    public net.minecraft.world.item.ItemStack menuItem(int slot){return slot==0?input:catalyst;}
    public static boolean acceptsMenuItem(int slot,net.minecraft.world.item.ItemStack stack){
        return !stack.isEmpty()&&(slot==0?(MoltenMetals.recipe(stack.getItem())!=null||RunicRecovery.of(stack)!=null):slot==1&&RunicAlloy.forCatalyst(stack.getItem())!=null);
    }
    public void setMenuItem(int slot,net.minecraft.world.item.ItemStack stack){
        if(!(level instanceof ServerLevel)||slot<0||slot>1||!stack.isEmpty()&&!acceptsMenuItem(slot,stack))return;
        if(slot==0){
            if(stack.isEmpty()||!net.minecraft.world.item.ItemStack.isSameItemSameTags(input,stack))progress=0;
            input=stack;
        }else catalyst=stack;
        setChanged();
    }
    public void menuInventoryChanged(){if(input.isEmpty())progress=0;setChanged();}
    public int meltProgress(){return progress;}
    public boolean heatingEnabled(){return enabled;}
    public int storedEnergy(MagicEnergyType type){return energy.stored(type);}
    public RunicForgePattern.Chamber menuChamber(){return validation==null?null:validation.chamber();}
    public int maxTemperature(){var c=menuChamber();return c==null?AMBIENT:Math.min(3500,800+200*c.heaters()+150*c.stabilizers());}
    public String alloyFromMenu(){return alloy(RunicAlloy.forCatalyst(catalyst.getItem()),catalyst);}
    public net.minecraft.world.item.ItemStack removeCatalyst(){var result=catalyst;catalyst=net.minecraft.world.item.ItemStack.EMPTY;setChanged();return result;}
    private final int[] molten=new int[MoltenMetals.values().length];
    private int temperature = AMBIENT;
    private boolean enabled;
    private RunicForgePattern.Validation validation;
    private RunicForgePattern.Chamber renderChamber;
    private int[] lastSyncedMolten = new int[0];
    private int lastSyncedHeat=-1;
    private boolean heatingVisual,lastSyncedHeating;
    public boolean renderHeating(){return heatingVisual;}
    public RunicForgePattern.Chamber renderChamber() { return renderChamber; }
    public int moltenAmount(MoltenMetals metal) { return molten[metal.ordinal()]; }
    private void syncRender() {
        if (!(level instanceof ServerLevel server)) return;
        var next = validation != null && validation.complete() ? validation.chamber() : null;
        int heat=temperature/25;
        if (!java.util.Objects.equals(next,renderChamber)
                || !java.util.Arrays.equals(lastSyncedMolten,molten)
                || heat!=lastSyncedHeat || heatingVisual!=lastSyncedHeating) {
            lastSyncedHeat=heat;
            lastSyncedHeating=heatingVisual;
            renderChamber=next;
            lastSyncedMolten=molten.clone();
            server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
        }
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag=new CompoundTag();
        tag.putIntArray("MoltenMetals",molten);
        tag.putInt("RenderTemperature",temperature);
        tag.putBoolean("RenderHeating",heatingVisual);
        if(renderChamber!=null) {
            tag.putLong("RenderMin",renderChamber.min().asLong());
            tag.putLong("RenderMax",renderChamber.max().asLong());
        }
        return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag) {
        temperature=Math.max(AMBIENT,Math.min(3500,tag.getInt("RenderTemperature")));
        heatingVisual=tag.getBoolean("RenderHeating");
        int[] amounts=tag.getIntArray("MoltenMetals");
        for(int i=0;i<molten.length;i++) molten[i]=i<amounts.length?Math.max(0,Math.min(512000,amounts[i])):0;
        renderChamber=tag.contains("RenderMin")&&tag.contains("RenderMax")
            ? new RunicForgePattern.Chamber(BlockPos.of(tag.getLong("RenderMin")),BlockPos.of(tag.getLong("RenderMax")),0,0,0):null;
    }
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        if(renderChamber==null) return new net.minecraft.world.phys.AABB(worldPosition);
        return new net.minecraft.world.phys.AABB(renderChamber.min(),renderChamber.max().offset(1,1,1))
            .minmax(new net.minecraft.world.phys.AABB(worldPosition));
    }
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
    public RunicForgePattern.Chamber validatedChamber() {
        if (!(level instanceof ServerLevel server)) return null;
        validation=RunicForgePattern.validate(server,worldPosition);
        return validation.chamber();
    }
    public int drainMetal(MoltenMetals metal,int amount,boolean simulate) {
        if (!(level instanceof ServerLevel)||amount<=0||validatedChamber()==null
                ||temperature<metal.meltingPoint) return 0;
        int taken=Math.min(amount,molten[metal.ordinal()]);
        if(!simulate&&taken>0) { molten[metal.ordinal()]-=taken; setChanged(); syncRender(); }
        return taken;
    }
    public String alloy(RunicAlloy recipe,net.minecraft.world.item.ItemStack catalyst) {
        if(!(level instanceof ServerLevel)||recipe==null||catalyst.isEmpty()||catalyst.getItem()!=recipe.catalyst)return "Invalid catalyst";
        var c=validatedChamber();
        if(c==null||!enabled)return "Enable heating in a valid chamber";
        if(temperature<recipe.temperature)return "Alloy requires "+recipe.temperature+" degrees";
        for(var entry:recipe.inputs.entrySet())if(moltenAmount(entry.getKey())<entry.getValue())
            return "Needs "+entry.getValue()+" mB "+entry.getKey().name();
        if(totalMolten()>c.capacityMb())return "Chamber over capacity";
        int fire=recipe.amount*2,arcane=recipe.amount/24;
        if(energy.extract(MagicEnergyType.FIRE,fire,true)!=fire||energy.extract(MagicEnergyType.ARCANE,arcane,true)!=arcane)
            return "Insufficient Fire or Arcane ME for alloying";
        energy.extract(MagicEnergyType.FIRE,fire,false);
        energy.extract(MagicEnergyType.ARCANE,arcane,false);
        for(var entry:recipe.inputs.entrySet())molten[entry.getKey().ordinal()]-=entry.getValue();
        molten[recipe.output.ordinal()]+=recipe.amount;
        catalyst.shrink(1);setChanged();syncRender();
        return "Created "+recipe.amount+" mB "+recipe.output.name();
    }
    public String repair(net.minecraft.server.level.ServerPlayer player,net.minecraft.world.item.ItemStack equipment){
        if(!(level instanceof ServerLevel)||!equipment.isDamageableItem())return "Not repairable equipment";
        var recovery=RunicRecovery.of(equipment);
        if(recovery==null)return "Not valid fused equipment";
        int damage=equipment.getDamageValue(),max=equipment.getMaxDamage();
        if(damage<=0||max<=0)return "Equipment already at full durability";
        var chamber=validatedChamber();
        if(chamber==null||!enabled)return "Enable heating in a valid crucible";
        if(temperature<recovery.temperature())return "Repair requires "+recovery.temperature()+" degrees";
        var metals=recovery.repairMetals(damage,max);
        var fabrics=recovery.repairFabrics(damage,max);
        for(var entry:metals.entrySet())if(moltenAmount(entry.getKey())<entry.getValue())
            return "Repair requires "+entry.getValue()+" mB "+entry.getKey().name();
        var inventory=player.getInventory();
        for(var material:fabrics){
            int count=0;
            for(var s:inventory.items)if(net.minecraft.world.item.ItemStack.isSameItemSameTags(s,material))count+=s.getCount();
            if(count<material.getCount())return "Repair requires "+material.getCount()+" "+material.getHoverName().getString();
        }
        int volume=metals.values().stream().mapToInt(Integer::intValue).sum();
        int fire=volume*2,arcane=Math.max(1,(volume+23)/24);
        if(energy.extract(MagicEnergyType.FIRE,fire,true)!=fire||energy.extract(MagicEnergyType.ARCANE,arcane,true)!=arcane)
            return "Insufficient Fire or Arcane ME for repair";
        energy.extract(MagicEnergyType.FIRE,fire,false);energy.extract(MagicEnergyType.ARCANE,arcane,false);
        metals.forEach((metal,amount)->molten[metal.ordinal()]-=amount);
        for(var material:fabrics){
            int left=material.getCount();
            for(var s:inventory.items){
                if(left<=0)break;
                if(net.minecraft.world.item.ItemStack.isSameItemSameTags(s,material)){int take=Math.min(left,s.getCount());s.shrink(take);left-=take;}
            }
        }
        equipment.setDamageValue(0);inventory.setChanged();setChanged();syncRender();
        return "Equipment fully repaired; original composition preserved";
    }
    public int totalMolten() { return java.util.Arrays.stream(molten).sum(); }
    public String moltenStatus() {
        StringBuilder b=new StringBuilder("Molten storage: "+totalMolten()+" mB");
        for(MoltenMetals m:MoltenMetals.values()) if(molten[m.ordinal()]>0)
            b.append(" | ").append(m.name()).append(": ").append(molten[m.ordinal()]).append(" mB");
        return b.append(" | Input: ").append(input.isEmpty()?"empty":input.getCount()+" "+input.getHoverName().getString()).append(" | Melt progress: ").append(progress).append("/40").toString();
    }
    public int insert(net.minecraft.world.item.ItemStack stack) {
        if(!(level instanceof ServerLevel server)||(MoltenMetals.recipe(stack.getItem())==null&&RunicRecovery.of(stack)==null)
            ||!RunicForgePattern.validate(server,worldPosition).complete()) return 0;
        if(!input.isEmpty()&&!net.minecraft.world.item.ItemStack.isSameItemSameTags(input,stack)) return 0;
        int count=Math.min(stack.getCount(),stack.getMaxStackSize()-input.getCount());
        if(count<=0) return 0;
        if(input.isEmpty()) { input=stack.copy(); input.setCount(count); } else input.grow(count);
        setChanged(); return count;
    }
    public net.minecraft.world.item.ItemStack removeInput() {
        var result=input; input=net.minecraft.world.item.ItemStack.EMPTY; progress=0; setChanged(); return result;
    }
    private void melt(RunicForgePattern.Chamber c) {
        if(input.isEmpty()) return;
        var recovery=RunicRecovery.of(input);
        if(recovery!=null){
            if(temperature<recovery.temperature()||totalMolten()+recovery.volume()>c.capacityMb())return;
            progress+=5;
            if(progress>=40){
                recovery.metals().forEach((metal,amount)->molten[metal.ordinal()]+=amount);
                for(var fabric:recovery.fabrics())net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+1,worldPosition.getZ()+.5,fabric.copy());
                input.shrink(1);progress=0;
            }
            setChanged();return;
        }
        var recipe=MoltenMetals.recipe(input.getItem());
        if(recipe==null||temperature<recipe.metal().meltingPoint||totalMolten()+recipe.amount()>c.capacityMb()) return;
        progress+=5;
        if(progress>=40) {
            molten[recipe.metal().ordinal()]+=recipe.amount(); input.shrink(1); progress=0;
        }
        setChanged();
    }
    public int temperature() { return temperature; }
    public void tickServer() {
        if (!(level instanceof ServerLevel server)) return;
        if (validation==null || server.getGameTime()%20==0)
            validation=RunicForgePattern.validate(server,worldPosition);
        syncRender();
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
                melt(c);
                setChanged();
                if(server.getGameTime()%10==0) {
                    double x=(c.min().getX()+c.max().getX()+1)/2.0;
                    double z=(c.min().getZ()+c.max().getZ()+1)/2.0;
                    server.sendParticles(ParticleTypes.WITCH,x,c.min().getY()+0.25,z,4,
                        c.width()*0.2,0.1,c.depth()*0.2,0.01);
                    server.sendParticles(ParticleTypes.FLAME,x,c.min().getY()+0.4,z,8,
                        c.width()*0.15,0.12,c.depth()*0.15,0.01);
                    emitCoreSparks(server,c);
                }
            }
        }
        heatingVisual=heated;
        if(!heated) temperature=Math.max(AMBIENT,temperature-6);
        if(old!=temperature||wasEnabled!=enabled) setChanged();
        syncRender();
    }
    /** Bounded rotating sample of actual heater positions; no new energy consumption. */
    private void emitCoreSparks(ServerLevel server,RunicForgePattern.Chamber c){
        int width=c.width()+2,depth=c.depth()+2;
        int floor=width*depth;
        int perimeter=2*width+2*(depth-2);
        int count=floor+c.height()*perimeter;
        int start=(int)((server.getGameTime()/10*19)%count);
        for(int i=0;i<Math.min(32,count);i++){
            int n=(start+i)%count;
            int x,z,y;
            if(n<floor){x=n%width;z=n/width;y=-1;}
            else{
                int p=n-floor;y=p/perimeter;p%=perimeter;
                if(p<width){x=p;z=0;}
                else if(p<2*width){x=p-width;z=depth-1;}
                else{x=(p-2*width)%2==0?0:width-1;z=1+(p-2*width)/2;}
            }
            BlockPos pos=c.min().offset(x-1,y,z-1);
            if(!server.hasChunkAt(pos)||!server.getBlockState(pos).is(com.ourmagic.registry.ModBlocks.ARCANE_HEATING_CORE.get()))continue;
            double px=pos.getX()+.5,pz=pos.getZ()+.5,py=pos.getY()+.98;
            server.sendParticles(ParticleTypes.FLAME,px,py,pz,2,.18,.04,.18,.008);
            server.sendParticles(ParticleTypes.ENCHANT,px,py+.1,pz,2,.18,.08,.18,.03);
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        energy.load(tag.getCompound("ArcaneEnergy"));
        temperature=Math.max(AMBIENT,Math.min(3500,tag.getInt("Temperature")));
        enabled=tag.getBoolean("HeatingEnabled");
        validation=null;
        input=net.minecraft.world.item.ItemStack.of(tag.getCompound("MeltInput"));
        catalyst=net.minecraft.world.item.ItemStack.of(tag.getCompound("AlloyCatalyst"));
        progress=Math.max(0,Math.min(35,tag.getInt("MeltProgress")));
        int[] saved=tag.getIntArray("MoltenMetals");
        for(int i=0;i<molten.length;i++) molten[i]=i<saved.length?Math.max(0,Math.min(512000,saved[i])):0;
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag stored=new CompoundTag();
        energy.save(stored);
        tag.put("ArcaneEnergy",stored);
        tag.putInt("Temperature",temperature);
        tag.putBoolean("HeatingEnabled",enabled);
        tag.put("MeltInput",input.save(new CompoundTag()));
        tag.put("AlloyCatalyst",catalyst.save(new CompoundTag()));
        tag.putInt("MeltProgress",progress);
        tag.putIntArray("MoltenMetals",molten);
    }
}
