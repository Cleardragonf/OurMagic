package com.ourmagic.block.entity;
import com.ourmagic.block.CulinaryProcessorBlock;
import com.ourmagic.cooking.CulinaryMastery;
import com.ourmagic.recipe.*;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class CulinaryProcessorEntity extends BlockEntity {
    private final NonNullList<ItemStack> inputs=NonNullList.withSize(3,ItemStack.EMPTY);
    private final NonNullList<ItemStack> outputs=NonNullList.withSize(4,ItemStack.EMPTY);
    private ResourceLocation active;
    private int elapsed,total;
    private UUID chef;
    public CulinaryProcessorEntity(BlockPos p,BlockState s){super(ModBlockEntities.CULINARY_PROCESSOR.get(),p,s);}
    private CulinaryProcessingRecipe.Station station(){return ((CulinaryProcessorBlock)getBlockState().getBlock()).station();}
    private SimpleContainer container(){return new SimpleContainer(inputs.toArray(new ItemStack[0]));}
    public boolean busy(){return active!=null;}
    public boolean ready(){return outputs.stream().anyMatch(s->!s.isEmpty());}
    public int percent(){return total>0?(int)((long)elapsed*100/total):0;}
    public ItemStack displayItem(int i){return ready()?outputs.get(i):inputs.get(i);}
    public void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    public int inputCount(){return (int)inputs.stream().filter(s->!s.isEmpty()).count();}
    private List<CulinaryProcessingRecipe> recipes(){return level.getRecipeManager().getAllRecipesFor(ModRecipeSerializers.CULINARY_PROCESSING_TYPE.get()).stream().filter(r->r.station()==station()).sorted(Comparator.comparing(r->r.getId().toString())).toList();}
    public boolean insert(ItemStack stack){if(level==null||busy()||ready()||stack.isEmpty()||recipes().stream().noneMatch(r->r.allows(stack)))return false;for(int i=0;i<3;i++)if(inputs.get(i).isEmpty()){inputs.set(i,stack.copyWithCount(1));sync();return true;}return false;}
    public boolean start(UUID owner){if(level==null||busy()||ready())return false;var match=recipes().stream().filter(r->r.matches(container(),level)).findFirst();if(match.isEmpty())return false;active=match.get().getId();total=match.get().ticks();elapsed=0;chef=owner;sync();return true;}
    public ItemStack collect(boolean raw){if(busy())return ItemStack.EMPTY;var list=raw?inputs:outputs;for(int i=0;i<list.size();i++)if(!list.get(i).isEmpty()){ItemStack stack=list.set(i,ItemStack.EMPTY);sync();return stack;}return ItemStack.EMPTY;}
    private void clearJob(){active=null;elapsed=total=0;chef=null;sync();}
    public static void tick(Level l,BlockPos p,BlockState s,CulinaryProcessorEntity e){
        if(!e.busy())return;
        var recipe=l.getRecipeManager().byKey(e.active).orElse(null);
        if(!(recipe instanceof CulinaryProcessingRecipe r)||r.station()!=e.station()||!r.matches(e.container(),l)||r.ticks()!=e.total){e.clearJob();return;}
        if(e.elapsed==0&&s.is(com.ourmagic.registry.ModBlocks.ARCANE_MIXING_BOWL.get())&&e.chef!=null&&l instanceof net.minecraft.server.level.ServerLevel server){
            var owner=server.getServer().getPlayerList().getPlayer(e.chef);
            if(owner!=null&&owner.level()==l&&owner.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<64&&com.ourmagic.cooking.CulinaryMagic.spend(owner,4))e.elapsed=e.total/2;
        }
        if(++e.elapsed<e.total){if(e.elapsed%10==0)e.sync();else e.setChanged();return;}
        ItemStack result=r.assemble(e.container(),l.registryAccess());if(result.isEmpty()){e.clearJob();return;}
        CulinaryMastery.finishAt(l,p,e.chef,r.getId(),result);e.outputs.set(0,result);
        for(int i=0;i<3;i++){ItemStack input=e.inputs.get(i);if(!input.isEmpty()&&input.hasCraftingRemainingItem())e.outputs.set(i+1,input.getCraftingRemainingItem());e.inputs.set(i,ItemStack.EMPTY);}
        e.clearJob();
    }
    public void dropContents(){if(level==null||level.isClientSide)return;for(var list:List.of(inputs,outputs))for(int i=0;i<list.size();i++){if(!list.get(i).isEmpty())Block.popResource(level,worldPosition,list.get(i));list.set(i,ItemStack.EMPTY);}clearJob();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.put("Inputs",ContainerHelper.saveAllItems(new CompoundTag(),inputs));tag.put("Outputs",ContainerHelper.saveAllItems(new CompoundTag(),outputs));if(active!=null){tag.putString("Recipe",active.toString());tag.putInt("Elapsed",elapsed);tag.putInt("Total",total);if(chef!=null)tag.putUUID("Chef",chef);}}
    @Override public void load(CompoundTag tag){super.load(tag);inputs.clear();outputs.clear();ContainerHelper.loadAllItems(tag.getCompound("Inputs"),inputs);ContainerHelper.loadAllItems(tag.getCompound("Outputs"),outputs);active=tag.contains("Recipe")?ResourceLocation.tryParse(tag.getString("Recipe")):null;total=Math.max(0,Math.min(72000,tag.getInt("Total")));elapsed=Math.max(0,Math.min(total,tag.getInt("Elapsed")));chef=tag.hasUUID("Chef")?tag.getUUID("Chef"):null;if(total==0||ready()){active=null;chef=null;total=elapsed=0;}}
}
