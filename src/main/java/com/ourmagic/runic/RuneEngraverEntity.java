package com.ourmagic.runic;

import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Holds one paid-for, dormant inscription transaction until physical collection. */
public final class RuneEngraverEntity extends BlockEntity {
    public static final int DURATION=80;
    private ItemStack equipment=ItemStack.EMPTY;
    private String glyphText="";
    private int color=0xB88AFF, remaining;
    private long visualStart;
    public RuneEngraverEntity(BlockPos p,BlockState s){super(ModBlockEntities.RUNE_ENGRAVER.get(),p,s);}
    public boolean occupied(){return !equipment.isEmpty();}
    public boolean active(){return occupied()&&remaining>0;}
    public ItemStack displayItem(){return equipment.copy();}
    public String glyphText(){return glyphText;}
    public int glyphColor(){return color;}
    public float progress(float partial){
        if(!occupied())return 0;
        if(!active())return 1;
        return level==null?0:Math.max(0,Math.min(1,(level.getGameTime()-visualStart+partial)/DURATION));
    }
    // Caller has already validated the inscription on a copy and will consume its ingredients in the same server tick.
    void begin(ItemStack held,ItemStack engraved,String text,int tint){
        if(!(level instanceof ServerLevel server)||occupied()||held.isEmpty()||engraved.isEmpty())throw new IllegalStateException("Invalid engraving transaction");
        int count=RunicInscriptions.kind(held)==RunicAssembly.ARROW?held.getCount():1;
        equipment=engraved.copyWithCount(count);held.shrink(count);
        glyphText=text; color=tint&0xffffff; remaining=DURATION;visualStart=server.getGameTime();
        sync();
        server.playSound(null,worldPosition,SoundEvents.ENCHANTMENT_TABLE_USE,SoundSource.BLOCKS,.55f,1.25f);
    }
    public void tickServer(){
        if(!(level instanceof ServerLevel server)||!active())return;
        --remaining;setChanged();
        double x=worldPosition.getX()+.5,y=worldPosition.getY()+1.22,z=worldPosition.getZ()+.5;
        if(remaining==0){
            server.sendParticles(ParticleTypes.END_ROD,x,y,z,18,.28,.12,.28,.03);
            server.playSound(null,worldPosition,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.35f,1.8f);
            sync();
        }else if(remaining%5==0){
            double a=server.getGameTime()*.16;
            server.sendParticles(ParticleTypes.ENCHANT,x+Math.cos(a)*.30,y+.08,z+Math.sin(a)*.30,3,.04,.04,.04,.01);
        }
    }
    public void collect(Player player){
        if(!(level instanceof ServerLevel)||!occupied()||active())return;
        ItemStack result=equipment;clear();
        if(!player.getInventory().add(result))player.drop(result,false);
    }
    public void dropEquipment(){
        if(level instanceof ServerLevel&&occupied()){
            // The inscription and ingredients have already been committed; return that single item even if interrupted.
            Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),equipment);
            clear();
        }
    }
    private void clear(){equipment=ItemStack.EMPTY;glyphText="";remaining=0;visualStart=0;sync();}
    private void sync(){setChanged();if(level instanceof ServerLevel server)server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public void onLoad(){
        super.onLoad();
        if(level instanceof ServerLevel&&active())visualStart=level.getGameTime()-(DURATION-remaining);
    }
    private void read(CompoundTag tag){
        equipment=ItemStack.of(tag.getCompound("Equipment"));
        glyphText=tag.getString("GlyphText");color=tag.getInt("GlyphColor")&0xffffff;
        remaining=occupied()?Math.max(0,Math.min(DURATION,tag.getInt("Remaining"))):0;
    }
    private void write(CompoundTag tag){
        tag.put("Equipment",equipment.save(new CompoundTag()));tag.putString("GlyphText",glyphText);
        tag.putInt("GlyphColor",color);tag.putInt("Remaining",remaining);
    }
    @Override public void load(CompoundTag tag){super.load(tag);read(tag);}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);write(tag);}
    @Override public CompoundTag getUpdateTag(){CompoundTag tag=new CompoundTag();write(tag);tag.putLong("VisualStart",visualStart);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){read(tag);visualStart=tag.getLong("VisualStart");}
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition).inflate(.4,0,.4).expandTowards(0,1.4,0);}
}
