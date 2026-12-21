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
    private int progress,flip;
    private boolean basted;
    public boolean flip(){if(finished||contents.isEmpty()||flip!=0)return false;int rating=com.ourmagic.cooking.CookingTechnique.flip(progress,160);if(rating==0)return false;flip=rating;sync();return true;}
    public boolean baste(){if(finished||contents.isEmpty()||basted||!com.ourmagic.cooking.CookingTechnique.baste(progress,160))return false;basted=true;sync();return true;}
    private java.util.UUID chef;
    public void setChef(java.util.UUID id){chef=id;setChanged();}
    private boolean finished;
    private String recipeId="";
    public SkilletEntity(BlockPos p,BlockState s){super(ModBlockEntities.SKILLET.get(),p,s);}
    public ItemStack contents(){return contents;}
    public boolean finished(){return finished;}
    public int progress(){return progress;}
    public void setContents(ItemStack stack){contents=stack.copy();chef=null;progress=0;flip=0;basted=false;finished=false;recipeId="";sync();}
    private void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    public static void tick(Level level,BlockPos pos,BlockState state,SkilletEntity pan){
        if(pan.finished||pan.contents.isEmpty())return;
        var c=new SimpleContainer(pan.contents.copy());
        var match=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.FRYING_TYPE.get(),c,level);
        if(match.isEmpty()){if(pan.progress!=0){pan.progress=0;pan.recipeId="";pan.setChanged();}return;}
        var recipe=match.get();
        if(!pan.recipeId.equals(recipe.getId().toString())){pan.progress=0;pan.flip=0;pan.basted=false;pan.recipeId=recipe.getId().toString();pan.setChanged();}
        int heat=CookingHeat.units(level,pos);if(heat==0)return;
        if((pan.progress+=heat)>=160){pan.contents=recipe.assemble(c,level.registryAccess());com.ourmagic.cooking.CulinaryMastery.finishAt(level,pos,pan.chef,recipe.getId(),pan.contents,com.ourmagic.cooking.CookingTechnique.modifier(pan.flip,pan.basted)+com.ourmagic.cooking.PreparationQuality.bonus(c.getItem(0)));pan.chef=null;pan.finished=true;pan.sync();}else if(pan.progress%10==0)pan.sync();else pan.setChanged();
    }
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);if(chef!=null)tag.putUUID("Chef",chef);tag.put("Contents",contents.save(new CompoundTag()));tag.putInt("Progress",progress);tag.putInt("Flip",flip);tag.putBoolean("Basted",basted);tag.putBoolean("Finished",finished);tag.putString("Recipe",recipeId);}
    @Override public void load(CompoundTag tag){super.load(tag);chef=tag.hasUUID("Chef")?tag.getUUID("Chef"):null;contents=ItemStack.of(tag.getCompound("Contents"));progress=Math.max(0,Math.min(160,tag.getInt("Progress")));flip=Math.max(-1,Math.min(1,tag.getInt("Flip")));basted=tag.getBoolean("Basted");finished=tag.getBoolean("Finished");recipeId=tag.getString("Recipe");}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
