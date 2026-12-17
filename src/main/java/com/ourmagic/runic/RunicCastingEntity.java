package com.ourmagic.runic;
import com.ourmagic.registry.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

public final class RunicCastingEntity extends BlockEntity implements IFluidHandler {
    private ItemStack mold=ItemStack.EMPTY,output=ItemStack.EMPTY;
    private FluidStack liquid=FluidStack.EMPTY;
    private int cooling;
    private LazyOptional<IFluidHandler> cap=LazyOptional.of(()->this);
    public RunicCastingEntity(BlockPos p,BlockState s){super(ModBlockEntities.RUNIC_CASTING.get(),p,s);}
    private boolean basin(){return getBlockState().is(ModBlocks.RUNIC_CASTING_BASIN.get());}
    private RunicPart part(){for(var p:RunicPart.values())if(mold.is(ModItems.RUNIC_MOLDS.get(p).get()))return p;return null;}
    private int required(){var p=part();return basin()?1296:p==null?0:p.amount;}
    private static MoltenMetals metal(FluidStack f){for(var m:MoltenMetals.values())if(f.getFluid()==m.source.get())return m;return null;}
    @Override public <T> LazyOptional<T> getCapability(Capability<T> c,Direction side){
        return c==ForgeCapabilities.FLUID_HANDLER&&(side==null||side==Direction.UP)&&!isRemoved()?cap.cast():super.getCapability(c,side);
    }
    @Override public void invalidateCaps(){super.invalidateCaps();cap.invalidate();}
    @Override public void reviveCaps(){super.reviveCaps();cap=LazyOptional.of(()->this);}
    @Override public int getTanks(){return 1;}
    @Override public FluidStack getFluidInTank(int tank){return tank==0?liquid.copy():FluidStack.EMPTY;}
    @Override public int getTankCapacity(int tank){return tank==0?required():0;}
    @Override public boolean isFluidValid(int tank,FluidStack f){return tank==0&&required()>0&&metal(f)!=null;}
    @Override public int fill(FluidStack f,FluidAction action){
        if(!(level instanceof ServerLevel)||f.isEmpty()||!isFluidValid(0,f)||!output.isEmpty()||(!liquid.isEmpty()&&!liquid.isFluidEqual(f)))return 0;
        int accepted=Math.max(0,Math.min(f.getAmount(),required()-liquid.getAmount()));
        if(accepted>0&&action.execute()){
            if(liquid.isEmpty()){liquid=f.copy();liquid.setAmount(accepted);}else liquid.grow(accepted);
            setChanged();
            if(level instanceof ServerLevel server)server.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA,worldPosition.getX()+.5,worldPosition.getY()+.85,worldPosition.getZ()+.5,2,.1,.03,.1,0);
        }
        return accepted;
    }
    @Override public FluidStack drain(FluidStack f,FluidAction action){return FluidStack.EMPTY;}
    @Override public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
    public void tickServer(){
        if(!(level instanceof ServerLevel)||required()<=0||liquid.getAmount()!=required()||!output.isEmpty())return;
        if(++cooling>=40){
            var m=metal(liquid);
            if(m==null)return;
            output=basin()?new ItemStack(m.blockItem()):part().create(m);
            liquid=FluidStack.EMPTY;cooling=0;
            if(level instanceof ServerLevel server){server.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,worldPosition.getX()+.5,worldPosition.getY()+.9,worldPosition.getZ()+.5,8,.18,.08,.18,.015);server.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,net.minecraft.sounds.SoundSource.BLOCKS,.35f,1.5f);}
        }
        setChanged();
    }
    public String interact(Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        if(held.isEmpty()){
            if(!output.isEmpty()){
                ItemStack result=output;output=ItemStack.EMPTY;
                if(!player.getInventory().add(result))player.drop(result,false);
                setChanged();return "Cast collected";
            }
            if(player.isShiftKeyDown()&&liquid.isEmpty()&&!mold.isEmpty()){
                ItemStack result=mold;mold=ItemStack.EMPTY;
                if(!player.getInventory().add(result))player.drop(result,false);
                setChanged();return "Mold removed";
            }
            return "Casting: "+liquid.getAmount()+"/"+required()+" mB | Cooling "+cooling+"/40";
        }
        if(!basin()&&mold.isEmpty()&&liquid.isEmpty()&&output.isEmpty()){
            for(var p:RunicPart.values())if(held.is(ModItems.RUNIC_MOLDS.get(p).get())){
                mold=held.copy();mold.setCount(1);held.shrink(1);setChanged();return "Installed "+p.id+" mold";
            }
        }
        return "Collect output or remove empty mold first";
    }
    public void dropItems(){if(level!=null){Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),mold);Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),output);}}
    @Override public void load(CompoundTag tag){super.load(tag);mold=ItemStack.of(tag.getCompound("Mold"));output=ItemStack.of(tag.getCompound("Output"));liquid=FluidStack.loadFluidStackFromNBT(tag.getCompound("Liquid"));cooling=Math.max(0,Math.min(39,tag.getInt("Cooling")));}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.put("Mold",mold.save(new CompoundTag()));tag.put("Output",output.save(new CompoundTag()));tag.put("Liquid",liquid.writeToNBT(new CompoundTag()));tag.putInt("Cooling",cooling);}
}
