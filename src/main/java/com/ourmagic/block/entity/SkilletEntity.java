package com.ourmagic.block.entity;
import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.recipe.ModRecipeSerializers;
import com.ourmagic.cooking.CookingHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class SkilletEntity extends BlockEntity {
    private ItemStack contents=ItemStack.EMPTY;
    private int progress;
    private boolean finished;
    private String recipeId="";
    public SkilletEntity(BlockPos p,BlockState s){super(ModBlockEntities.SKILLET.get(),p,s);}
    public ItemStack contents(){return contents;}
    public boolean finished(){return finished;}
    public int progress(){return progress;}
    public void setContents(ItemStack stack){contents=stack.copy();progress=0;finished=false;recipeId="";sync();}
    private void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    public static void tick(Level level,BlockPos pos,BlockState state,SkilletEntity pan){
        if(pan.finished||pan.contents.isEmpty())return;
        var c=new SimpleContainer(pan.contents.copy());
        var match=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.FRYING_TYPE.get(),c,level);
        if(match.isEmpty()){if(pan.progress!=0){pan.progress=0;pan.recipeId="";pan.setChanged();}return;}
        var recipe=match.get();
        if(!pan.recipeId.equals(recipe.getId().toString())){pan.progress=0;pan.recipeId=recipe.getId().toString();pan.setChanged();}
        if(!CookingHeat.isHeated(level,pos))return;
        if(++pan.progress>=160){pan.contents=recipe.assemble(c,level.registryAccess());pan.finished=true;pan.sync();}else pan.setChanged();
    }
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.put("Contents",contents.save(new CompoundTag()));tag.putInt("Progress",progress);tag.putBoolean("Finished",finished);tag.putString("Recipe",recipeId);}
    @Override public void load(CompoundTag tag){super.load(tag);contents=ItemStack.of(tag.getCompound("Contents"));progress=Math.max(0,Math.min(160,tag.getInt("Progress")));finished=tag.getBoolean("Finished");recipeId=tag.getString("Recipe");}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
