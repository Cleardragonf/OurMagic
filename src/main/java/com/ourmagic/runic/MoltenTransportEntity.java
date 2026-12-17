package com.ourmagic.runic;

import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.joml.Vector3f;
import java.util.*;

public final class MoltenTransportEntity extends BlockEntity {
    private static final int CAPACITY=16000, RATE=72, MAX_PATH=64;
    private MoltenMetals selected=MoltenMetals.COPPER;
    private boolean open;
    // Transient rendering state: never saved or used as a source of fluid.
    private MoltenMetals pouringMetal;
    private long pourUntil;
    public MoltenMetals renderPourMetal(){
        return level!=null&&level.getGameTime()<pourUntil?pouringMetal:null;
    }
    private void updatePour(MoltenMetals metal,long until){
        if(pouringMetal==metal&&pourUntil==until)return;
        pouringMetal=metal;pourUntil=until;
        if(level instanceof ServerLevel server)
            server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    @Override public CompoundTag getUpdateTag(){
        CompoundTag tag=new CompoundTag();
        if(pouringMetal!=null){tag.putString("PourMetal",pouringMetal.id);tag.putLong("PourUntil",pourUntil);}
        return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag){
        pouringMetal=MoltenMetals.byId(tag.getString("PourMetal"));
        pourUntil=tag.getLong("PourUntil");
    }
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    private final FluidTank tank=new FluidTank(CAPACITY, stack->metalOf(stack)!=null) {
        @Override protected void onContentsChanged(){setChanged();}
    };
    private LazyOptional<IFluidHandler> cap=LazyOptional.of(()->tank);
    public MoltenTransportEntity(BlockPos pos,BlockState state){super(ModBlockEntities.MOLTEN_TRANSPORT.get(),pos,state);}
    private boolean reservoir(){return getBlockState().is(ModBlocks.MOLTEN_RESERVOIR.get());}
    private boolean faucet(){return getBlockState().is(ModBlocks.RUNIC_FAUCET.get());}
    private boolean drain(){return getBlockState().is(ModBlocks.CRUCIBLE_DRAIN.get());}
    private static MoltenMetals metalOf(FluidStack stack){
        for(var m:MoltenMetals.values()) if(stack.getFluid()==m.source.get()) return m;
        return null;
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability,Direction side){
        if(capability==ForgeCapabilities.FLUID_HANDLER&&reservoir()&&!isRemoved()) return cap.cast();
        return super.getCapability(capability,side);
    }
    @Override public void invalidateCaps(){super.invalidateCaps();cap.invalidate();}
    @Override public void reviveCaps(){super.reviveCaps();cap=LazyOptional.of(()->tank);}
    public String interact(boolean sneak){
        if(reservoir()) return "Molten reservoir: "+tank.getFluidAmount()+"/"+CAPACITY+" mB "+(tank.isEmpty()?"":tank.getFluid().getDisplayName().getString());
        if(drain()) {
            if(sneak){selected=MoltenMetals.values()[(selected.ordinal()+1)%MoltenMetals.values().length];setChanged();}
            return "Drain selected: "+selected.name()+" (sneak-click to cycle)";
        }
        if(faucet()){open=!open;setChanged();if(!open&&level!=null&&!level.hasNeighborSignal(worldPosition))updatePour(null,0);return "Faucet "+(open?"open":"closed");}
        return "";
    }
    private record Source(ArcaneCrucibleEntity crucible,MoltenMetals metal){}
    private Source findController(ServerLevel l,BlockPos drainPos,MoltenMetals metal){
        // A controller must own this drain on its validated perimeter.
        Source found=null;
        for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++)for(int y=-7;y<=0;y++){
            BlockPos p=drainPos.offset(x,y,z);
            if(!l.hasChunkAt(p)||!l.getBlockState(p).is(ModBlocks.ARCANE_CRUCIBLE.get())
                ||!(l.getBlockEntity(p) instanceof ArcaneCrucibleEntity c)) continue;
            var b=c.validatedChamber(); if(b==null) continue;
            int dx=drainPos.getX(),dy=drainPos.getY(),dz=drainPos.getZ();
            if(dy<b.min().getY()||dy>b.max().getY()||dx<b.min().getX()-1||dx>b.max().getX()+1||dz<b.min().getZ()-1||dz>b.max().getZ()+1)continue;
            if(dx!=b.min().getX()-1&&dx!=b.max().getX()+1&&dz!=b.min().getZ()-1&&dz!=b.max().getZ()+1)continue;
            if(found!=null)return null;
            found=new Source(c,metal);
        }
        return found;
    }
    private Source findSource(ServerLevel l){
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        Set<BlockPos> seen=new HashSet<>();
        queue.add(worldPosition);seen.add(worldPosition);
        MoltenTransportEntity endpoint=null;
        while(!queue.isEmpty()){
            BlockPos p=queue.removeFirst();
            for(Direction dir:Direction.values()){
                if(p.equals(worldPosition)&&dir==Direction.DOWN)continue;
                BlockPos q=p.relative(dir);
                if(seen.contains(q)||!l.hasChunkAt(q))continue;
                var s=l.getBlockState(q);
                if(s.is(ModBlocks.RUNIC_CONDUIT.get())){
                    if(seen.size()>=MAX_PATH)return null;
                    seen.add(q);queue.add(q);
                }else if(s.is(ModBlocks.CRUCIBLE_DRAIN.get())&&l.getBlockEntity(q) instanceof MoltenTransportEntity e){
                    seen.add(q);
                    if(endpoint!=null&&endpoint!=e)return null;
                    endpoint=e;
                }
            }
        }
        return endpoint==null?null:findController(l,endpoint.worldPosition,endpoint.selected);
    }
    public void tickServer(){
        if(!(level instanceof ServerLevel l)||!faucet())return;
        if(!open&&!l.hasNeighborSignal(worldPosition)){updatePour(null,0);return;}
        if(l.getGameTime()%5!=0)return;
        // Each successful transfer renews the short visual lease; failures expire naturally.
        BlockPos below=worldPosition.below();
        if(!l.hasChunkAt(below))return;
        var target=l.getBlockEntity(below); if(target==null)return;
        var handler=target.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).resolve().orElse(null);
        if(handler==null)return;
        Source source=findSource(l);if(source==null)return;
        int available=source.crucible.drainMetal(source.metal,RATE,true);if(available<=0)return;
        FluidStack liquid=new FluidStack(source.metal.source.get(),available);
        int accepted=handler.fill(liquid,IFluidHandler.FluidAction.SIMULATE);
        if(accepted<=0)return;
        liquid.setAmount(Math.min(available,accepted));
        int filled=handler.fill(liquid,IFluidHandler.FluidAction.EXECUTE);
        if(filled<=0)return;
        source.crucible.drainMetal(source.metal,Math.min(filled,available),false);
        updatePour(source.metal,l.getGameTime()+5);
        int color=source.metal.tint;
        var dust=new DustParticleOptions(new Vector3f(((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f),1.3f);
        for(int i=0;i<5;i++)l.sendParticles(dust,worldPosition.getX()+.5,worldPosition.getY()+.48-i*.10,worldPosition.getZ()+.5,1,.025,.025,.025,0);
    }
    @Override public void load(CompoundTag tag){
        super.load(tag);open=tag.getBoolean("Open");
        selected=MoltenMetals.values()[Math.max(0,Math.min(MoltenMetals.values().length-1,tag.getInt("Selected")))];
        tank.readFromNBT(tag.getCompound("Tank"));
    }
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putBoolean("Open",open);tag.putInt("Selected",selected.ordinal());tag.put("Tank",tank.writeToNBT(new CompoundTag()));
    }
}
