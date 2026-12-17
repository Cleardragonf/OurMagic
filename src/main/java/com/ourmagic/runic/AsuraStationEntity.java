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
    public static final int RITUAL_TICKS=160;
    private int progress;
    private int duration=RITUAL_TICKS;
    private java.util.List<Transfer> plan=java.util.List.of();
    private record Transfer(BlockPos pos,MagicEnergyType type,int amount){}
    private AsuraWorkshopPattern.Formation ritual;
    private java.util.Map<MagicEnergyType,Integer> requested=java.util.Map.of();
    private int renderRadius;
    public ItemStack displayItem(){return item.copy();}
    public int ritualProgress(){return progress;}
    public int ritualDuration(){return duration;}
    public int renderRadius(){return renderRadius;}
    public int pylonColor(){return element.color();}
    private void sync(){setChanged();if(level instanceof ServerLevel)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    private void cancel(){ritual=null;requested=java.util.Map.of();progress=0;duration=RITUAL_TICKS;plan=java.util.List.of();renderRadius=0;sync();}
    @Override public CompoundTag getUpdateTag(){
        CompoundTag t=new CompoundTag();t.put("Equipment",item.save(new CompoundTag()));t.putInt("Progress",progress);t.putInt("Duration",duration);t.putInt("Radius",renderRadius);t.putString("Element",element.serializedName());return t;
    }
    @Override public void handleUpdateTag(CompoundTag t){
        item=ItemStack.of(t.getCompound("Equipment"));progress=t.getInt("Progress");duration=Math.max(RITUAL_TICKS,t.getInt("Duration"));renderRadius=t.getInt("Radius");
        for(var type:MagicEnergyType.values())if(type.serializedName().equals(t.getString("Element")))element=type;
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(){return new net.minecraft.world.phys.AABB(worldPosition).inflate(2,3,2);}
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
            element=MagicEnergyType.values()[(element.ordinal()+1)%MagicEnergyType.values().length];sync();
        }
        return "Asura Pylon | "+element.displayName()+" ME "+energy.stored(element)+"/"+CAPACITY;
    }
    public MagicEnergyType element(){return element;}
    public int stored(){return energy.stored(element);}
    public ItemStack take(){var result=item;item=ItemStack.EMPTY;cancel();return result;}
    public String interact(Player player){
        if(!(level instanceof ServerLevel)||pylon())return "Not an empowerment pedestal";
        var held=player.getMainHandItem();
        if(player.isShiftKeyDown()&&held.isEmpty()&&!item.isEmpty()){
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,take());
            return "Equipment retrieved";
        }
        if(ritual!=null)return "Awakening ritual underway: "+progress+"/"+duration;
        var validation=AsuraWorkshopPattern.validate(level,worldPosition);
        if(!validation.complete())return "Asura Workshop: "+validation.error();
        if(!held.isEmpty()&&item.isEmpty()){
            RunicAssembly kind=null;
            for(var k:RunicAssembly.values())if(held.is(ModItems.RUNIC_EQUIPMENT.get(k).get())&&k.valid(held)){kind=k;break;}
            if(kind==null||kind==RunicAssembly.BLADE||kind==RunicAssembly.HILT)return "Requires complete fused equipment";
            item=held.copyWithCount(1);held.shrink(1);sync();
            return "Equipment placed; empty-hand right-click to begin awakening";
        }
        var f=validation.formation();
        if(held.isEmpty()&&!item.isEmpty()&&!player.isShiftKeyDown())return empower(f);
        StringBuilder status=new StringBuilder("Asura Workshop | ").append(f.radius()*2+1).append("x").append(f.radius()*2+1)
            .append(" | Tier ").append(f.tier()).append(" | ").append(f.pylons().size()).append(" pylons | Buffer capacity ").append(f.bufferCapacity()).append(" ME | Equipment: ").append(item.isEmpty()?"none":item.getHoverName().getString());
        for(BlockPos pos:f.pylons())if(level.getBlockEntity(pos) instanceof AsuraStationEntity e)
            status.append(" | ").append(e.element().displayName()).append(": ").append(e.stored());
        var expansions=AsuraWorkshopIntegration.inspect(level,new AsuraWorkshopIntegration.Parent(worldPosition,f));
        return status.append(" | ").append(expansions.description()).append(" | Empty-hand right-click to empower or recharge").toString();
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
        var transfers=new java.util.ArrayList<Transfer>();
        for(var entry:requirements.entrySet()){
            int remaining=entry.getValue();
            for(var e:pylons)if(e.element==entry.getKey()&&remaining>0){
                int amount=Math.min(remaining,e.stored());
                if(amount>0){transfers.add(new Transfer(e.getBlockPos(),entry.getKey(),amount));remaining-=amount;}
            }
            if(remaining>0)return "Insufficient planned mana";
        }
        plan=java.util.List.copyOf(transfers);
        ritual=formation;requested=java.util.Map.copyOf(requirements);progress=1;
        duration=RITUAL_TICKS+40*Math.max(0,requirements.size()-1);
        renderRadius=formation.radius();sync();
        return "Asura ritual begun | Tier "+formation.tier()+" | "+requirements.size()+" elements | "+duration/20+" seconds";
    }
    public void tickServer(){
        if(!(level instanceof ServerLevel server)||ritual==null)return;
        var validation=AsuraWorkshopPattern.validate(server,worldPosition);
        if(!validation.complete()||!ritual.equals(validation.formation())||!requested.equals(RunicInscriptions.requirements(item))){cancel();return;}
        var pylons=new java.util.ArrayList<AsuraStationEntity>();
        var available=new java.util.EnumMap<MagicEnergyType,Integer>(MagicEnergyType.class);
        for(var p:ritual.pylons()){
            if(!(server.getBlockEntity(p) instanceof AsuraStationEntity e)||!e.pylon()){cancel();return;}
            pylons.add(e);available.merge(e.element,e.stored(),Integer::sum);
        }
        for(var entry:requested.entrySet())if(available.getOrDefault(entry.getKey(),0)<entry.getValue()){cancel();return;}
        for(var transfer:plan){
            if(!(server.getBlockEntity(transfer.pos()) instanceof AsuraStationEntity e)||!e.pylon()||e.element!=transfer.type()||e.stored()<transfer.amount()){cancel();return;}
        }
        progress++;
        if(progress%8==0){
            sync();
            double cx=worldPosition.getX()+.5,cy=worldPosition.getY()+1.65,cz=worldPosition.getZ()+.5;
            for(var e:pylons){
                if(plan.stream().noneMatch(t->t.pos().equals(e.getBlockPos())))continue;
                var p=e.getBlockPos();int c=e.element.color();
                var dust=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f),.8f);
                for(int i=0;i<8;i++){
                    double f=(i+(progress%20)/20.0)/8.0;
                    server.sendParticles(dust,p.getX()+.5+(cx-p.getX()-.5)*f,p.getY()+1.05+(cy-p.getY()-1.05)*f,p.getZ()+.5+(cz-p.getZ()-.5)*f,1,0,0,0,0);
                }
            }
            for(int i=0;i<16;i++){
                double angle=i*Math.PI/8+progress*.045,radius=1.2+progress/(double)duration*.6;
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,cx+Math.cos(angle)*radius,cy-.35,cz+Math.sin(angle)*radius,1,0,0,0,0);
            }
        }
        if(progress<duration)return;
        var requirements=requested;
        // All-or-nothing final transfer: interruption never consumes any mana.
        for(var transfer:plan){
            var e=(AsuraStationEntity)server.getBlockEntity(transfer.pos());
            e.energy.extract(transfer.type(),transfer.amount(),false);e.setChanged();
        }
        boolean recharging=RunicInscriptions.awakened(item);
        RunicInscriptions.finishEmpowerment(item);
        for(var type:MagicEnergyType.values())if(RunicInscriptions.maxCharge(item,type)>0){
            var pulse=item.getOrCreateTag().getCompound("OurMagicArtifactPulse");pulse.putLong(type.serializedName(),server.getGameTime());item.getOrCreateTag().put("OurMagicArtifactPulse",pulse);
        }
        if(recharging)server.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,net.minecraft.sounds.SoundSource.BLOCKS,1f,1.2f);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,worldPosition.getX()+.5,worldPosition.getY()+1.65,worldPosition.getZ()+.5,48,.45,.45,.45,.08);
        server.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.BLOCKS,1f,.8f);
        cancel();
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
        ritual=null;requested=java.util.Map.of();plan=java.util.List.of();duration=RITUAL_TICKS;progress=0;renderRadius=0;
    }
}
