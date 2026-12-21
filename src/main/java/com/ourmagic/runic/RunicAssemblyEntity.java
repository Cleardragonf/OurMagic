package com.ourmagic.runic;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
public final class RunicAssemblyEntity extends BlockEntity {
    private RunicAssembly kind=RunicAssembly.BLADE;
    private final Map<String,ItemStack> parts=new LinkedHashMap<>();
    public static final int FUSION_TICKS=60;
    private int fusionRemaining;
    private ItemStack output=ItemStack.EMPTY;
    private long visualStart;
    public boolean fusing(){return fusionRemaining>0;}
    public boolean hasOutput(){return !output.isEmpty();}
    public boolean locked(){return fusing()||hasOutput();}
    public ItemStack displayOutput(){return output.copy();}
    public float fusionProgress(float partial){
        if(!fusing()||level==null)return 0;
        return Math.max(0,Math.min(1,(level.getGameTime()-visualStart+partial)/FUSION_TICKS));
    }
    public void syncVisuals(){
        setChanged();
        if(level instanceof net.minecraft.server.level.ServerLevel server)
            server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    @Override public CompoundTag getUpdateTag(){
        CompoundTag tag=new CompoundTag();writeAssembly(tag);tag.putLong("VisualStart",visualStart);return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag){
        readAssembly(tag);visualStart=tag.getLong("VisualStart");
    }
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(){
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(.4,0,.4).expandTowards(0,1.6,0);
    }
    public RunicAssemblyEntity(BlockPos p,BlockState s){super(ModBlockEntities.RUNIC_ASSEMBLY.get(),p,s);}
    public RunicAssembly blueprint(){return kind;}
    public ItemStack component(int index){
        if(index<0||index>=kind.slots.size())return ItemStack.EMPTY;
        return parts.getOrDefault(kind.slots.get(index).name(),ItemStack.EMPTY);
    }
    public void setComponent(int index,ItemStack stack){
        if(locked()||index<0||index>=kind.slots.size())return;
        var slot=kind.slots.get(index);
        if(stack.isEmpty())parts.remove(slot.name());
        else if(slot.accepts(stack)){var copy=stack.copy();copy.setCount(Math.min(copy.getCount(),kind==RunicAssembly.ARROW?copy.getMaxStackSize():1));parts.put(slot.name(),copy);}
        syncVisuals();
    }
    public boolean selectBlueprint(RunicAssembly next){
        if(locked()||!parts.isEmpty())return false;
        kind=next;syncVisuals();return true;
    }
    public ItemStack preview(){return kind.assemble(parts);}
    public boolean assembleFor(Player player){
        if(!(level instanceof net.minecraft.server.level.ServerLevel server)||locked()||preview().isEmpty())return false;
        fusionRemaining=FUSION_TICKS;visualStart=server.getGameTime();
        syncVisuals();
        server.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.BLOCKS,.6f,1f);
        return true;
    }
    public boolean collect(Player player){
        if(!(level instanceof net.minecraft.server.level.ServerLevel)||fusing()||output.isEmpty())return false;
        ItemStack result=output;output=ItemStack.EMPTY;syncVisuals();give(player,result);return true;
    }
    public void tickServer(){
        if(!(level instanceof net.minecraft.server.level.ServerLevel server)||!fusing())return;
        if(--fusionRemaining==0){
            ItemStack result=preview();
            if(!result.isEmpty()){
                int count=result.getCount();
                parts.values().forEach(s->s.shrink(count));parts.values().removeIf(ItemStack::isEmpty);
                output=result;fusionFeedback();
            }
            syncVisuals();return;
        }
        setChanged();
        if(fusionRemaining%5==0){
            double x=worldPosition.getX()+.5,y=worldPosition.getY()+1.2,z=worldPosition.getZ()+.5;
            float progress=1-fusionRemaining/(float)FUSION_TICKS;
            double radius=.6*(1-progress);
            for(int i=0;i<4;i++){
                double angle=server.getGameTime()*.16+i*Math.PI/2;
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,x+Math.cos(angle)*radius,y+Math.sin(progress*Math.PI)*.6,z+Math.sin(angle)*radius,1,.02,.02,.02,0);
            }
        }
    }
    private void fusionFeedback(){
        if(level instanceof net.minecraft.server.level.ServerLevel server){
            double x=worldPosition.getX()+.5,y=worldPosition.getY()+1.1,z=worldPosition.getZ()+.5;
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,x,y,z,32,.35,.2,.35,.08);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,x,y,z,12,.12,.12,.12,.025);
            server.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.ANVIL_USE,net.minecraft.sounds.SoundSource.BLOCKS,.55f,1.4f);
        }
    }
    private void give(Player p,ItemStack s){if(!s.isEmpty()&&!p.getInventory().add(s))p.drop(s,false);}
    public String interact(Player player,ItemStack held){
        if(fusing())return "Fusion in progress";
        if(hasOutput())return held.isEmpty()&&collect(player)?"Collected "+kind.id:"Collect the finished equipment first";
        if(held.isEmpty()){
            if(player.isShiftKeyDown()){
                if(!parts.isEmpty()){String last=null;for(String key:parts.keySet())last=key;give(player,parts.remove(last));syncVisuals();return "Removed "+last;}
                kind=RunicAssembly.values()[(kind.ordinal()+1)%RunicAssembly.values().length];syncVisuals();return "Blueprint: "+kind.id;
            }
            if(assembleFor(player))return "Fusing "+kind.id;
            return "Blueprint "+kind.id+" | Missing: "+kind.slots.stream().filter(s->!s.optional()&&!parts.containsKey(s.name())).map(RunicAssembly.Slot::name).toList();
        }
        for(var slot:kind.slots)if(!parts.containsKey(slot.name())&&slot.accepts(held)){
            int count=kind==RunicAssembly.ARROW?held.getCount():1;
            ItemStack piece=held.copyWithCount(count);parts.put(slot.name(),piece);held.shrink(count);syncVisuals();return "Installed "+slot.name();
        }
        return "No matching empty slot for "+kind.id;
    }
    public void dropParts(){
        if(level!=null){
            for(var p:parts.values())Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),p);
            if(!output.isEmpty())Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),output);
        }
        parts.clear();output=ItemStack.EMPTY;fusionRemaining=0;
    }
    @Override public void onLoad(){
        super.onLoad();
        if(level instanceof net.minecraft.server.level.ServerLevel&&fusing())visualStart=level.getGameTime()-(FUSION_TICKS-fusionRemaining);
    }
    @Override public void load(CompoundTag tag){super.load(tag);readAssembly(tag);}
    private void readAssembly(CompoundTag tag){
        try{kind=RunicAssembly.valueOf(tag.getString("Blueprint"));}catch(IllegalArgumentException e){kind=RunicAssembly.BLADE;}
        parts.clear();var data=tag.getCompound("Parts");
        for(var slot:kind.slots){var stack=ItemStack.of(data.getCompound(slot.name()));if(slot.accepts(stack)){stack.setCount(Math.min(stack.getCount(),kind==RunicAssembly.ARROW?stack.getMaxStackSize():1));parts.put(slot.name(),stack);}}
        output=ItemStack.of(tag.getCompound("Output"));
        fusionRemaining=Math.max(0,Math.min(FUSION_TICKS,tag.getInt("FusionRemaining")));
        if(!output.isEmpty()){fusionRemaining=0;}
        else if(fusing()&&preview().isEmpty())fusionRemaining=0;
    }
    private void writeAssembly(CompoundTag tag){
        tag.putString("Blueprint",kind.name());var data=new CompoundTag();
        parts.forEach((key,stack)->data.put(key,stack.save(new CompoundTag())));tag.put("Parts",data);
        tag.put("Output",output.save(new CompoundTag()));tag.putInt("FusionRemaining",fusionRemaining);
    }
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);writeAssembly(tag);}
}
