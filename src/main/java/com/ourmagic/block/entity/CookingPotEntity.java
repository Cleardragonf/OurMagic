package com.ourmagic.block.entity;
import com.ourmagic.cooking.CookingHeat;
import com.ourmagic.recipe.*;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class CookingPotEntity extends BlockEntity {
    private final NonNullList<ItemStack> inputs=NonNullList.withSize(3,ItemStack.EMPTY);
    private ItemStack meal=ItemStack.EMPTY;
    private int portions,progress,total;
    private boolean experimental,stirred;
    private int experimentalHeat;
    public boolean experimental(){return experimental;}
    public int experimentalHeat(){return experimentalHeat;}
    public boolean stirred(){return stirred;}
    public boolean experimentValid(){return com.ourmagic.cooking.ExperimentalCuisine.valid(inputs);}
    public boolean toggleExperiment(){if(saltBatch||count()!=0||portions>0)return false;experimental=!experimental;experimentalHeat=0;stirred=false;chef=null;sync();return true;}
    public boolean insertExperiment(ItemStack stack,java.util.UUID owner){
        if(!experimental||experimentalHeat>0||!com.ourmagic.cooking.ExperimentalCuisine.allows(stack))return false;
        for(int i=0;i<3;i++)if(inputs.get(i).isEmpty()){inputs.set(i,stack.copyWithCount(1));claimChef(owner);sync();return true;}return false;
    }
    public boolean stir(){if(!experimental||!experimentValid()||!com.ourmagic.cooking.ExperimentalTiming.canStir(experimentalHeat,stirred))return false;stirred=true;sync();return true;}
    public boolean canServeExperiment(){return experimental&&experimentValid()&&com.ourmagic.cooking.ExperimentalTiming.canServe(experimentalHeat);}
    public ItemStack serveExperiment(net.minecraft.server.level.ServerLevel server){
        if(!canServeExperiment())return ItemStack.EMPTY;
        var recipe=com.ourmagic.cooking.ExperimentalCuisine.recipeId(inputs);ItemStack result=com.ourmagic.cooking.ExperimentalCuisine.meal(inputs);
        result.getOrCreateTag().putString("ExperimentalOutcome",com.ourmagic.cooking.ExperimentalTiming.stage(experimentalHeat).name());
        com.ourmagic.cooking.CulinaryMastery.finishExperiment(server,chef,recipe,result,com.ourmagic.cooking.ExperimentalTiming.ruined(experimentalHeat),stirred);
        inputs.clear();chef=null;experimentalHeat=0;stirred=false;sync();return result;
    }
    public void discardHeatedExperiment(){if(experimental&&experimentalHeat>0){inputs.clear();chef=null;experimentalHeat=0;stirred=false;sync();}}

    private boolean saltBatch;
    private int saltProgress;
    public boolean saltBatch(){return saltBatch;}
    public boolean saltReady(){return saltBatch && saltProgress>=600;}
    public int saltPercent(){return saltProgress*100/600;}
    public boolean beginSalt(){if(experimental||saltBatch||count()!=0||portions>0)return false;saltBatch=true;saltProgress=0;sync();return true;}
    public ItemStack collectSalt(){if(!saltReady())return ItemStack.EMPTY;saltBatch=false;saltProgress=0;sync();return new ItemStack(com.ourmagic.registry.ModItems.CULINARY_SALT.get(),4);}
    private java.util.UUID chef;
    public void claimChef(java.util.UUID id){if(chef==null)chef=id;setChanged();}
    private String recipeId="";
    public CookingPotEntity(BlockPos pos,BlockState state){super(ModBlockEntities.COOKING_POT.get(),pos,state);}
    public ItemStack displayItem(int slot){return inputs.get(slot);}
    public ItemStack displayMeal(){return meal;}
    private void sync(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    public int count(){int n=0;for(ItemStack s:inputs)if(!s.isEmpty())n++;return n;}
    public int portions(){return portions;}
    public int percent(){return total>0?progress*100/total:0;}
    public boolean insert(ItemStack stack){
        if(experimental||saltBatch||portions>0||stack.isEmpty())return false;
        if(level==null||level.getRecipeManager().getAllRecipesFor(ModRecipeSerializers.POT_TYPE.get()).stream()
                .noneMatch(recipe->recipe.getIngredients().stream().anyMatch(ingredient->ingredient.test(stack))))return false;
        for(int i=0;i<3;i++)if(inputs.get(i).isEmpty()){inputs.set(i,stack.copyWithCount(1));reset();sync();return true;}
        return false;
    }
    public ItemStack removeInput(){if(experimental&&experimentalHeat>0)return ItemStack.EMPTY;for(int i=2;i>=0;i--)if(!inputs.get(i).isEmpty()){ItemStack s=inputs.set(i,ItemStack.EMPTY);reset();if(count()==0)chef=null;sync();return s;}return ItemStack.EMPTY;}
    public boolean canSeason(){
        return portions>0 && meal.getItem() instanceof com.ourmagic.item.SoupItem
            && com.ourmagic.cooking.CulinaryMastery.quality(meal)!=com.ourmagic.cooking.CulinaryMastery.Quality.RUINED
            && com.ourmagic.cooking.MealSeasoning.read(meal)==null
            && (meal.is(com.ourmagic.registry.ModItems.HEARTY_MUSHROOM_STEW.get())
                ||meal.is(com.ourmagic.registry.ModItems.HARVEST_STEW.get())
                ||meal.is(com.ourmagic.registry.ModItems.CREAMY_POTATO_SOUP.get())
                ||meal.is(com.ourmagic.registry.ModItems.ROASTED_CHICKEN_STEW.get()));
    }
    public boolean season(com.ourmagic.cooking.MealSeasoning seasoning){
        if(seasoning==null||!canSeason())return false;
        seasoning.write(meal);sync();return true;
    }
    public ItemStack serve(){if(portions<=0)return ItemStack.EMPTY;ItemStack s=meal.copy();if(--portions==0)meal=ItemStack.EMPTY;sync();return s;}
    private void reset(){progress=0;total=0;recipeId="";}
    public static void tick(Level level,BlockPos pos,BlockState state,CookingPotEntity pot){
        if(pot.experimental){
            if(pot.experimentValid()&&pot.experimentalHeat<com.ourmagic.cooking.ExperimentalCuisine.BURNT&&CookingHeat.isHeated(level,pos)){
                var previous=com.ourmagic.cooking.ExperimentalTiming.stage(pot.experimentalHeat);
                int units=CookingHeat.units(level,pos);
                if(level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE))units=2;
                if(units==0)return;
                pot.experimentalHeat=Math.min(com.ourmagic.cooking.ExperimentalTiming.BURNT,pot.experimentalHeat+units);
                if(state.is(com.ourmagic.registry.ModBlocks.SELF_STIRRING_POT.get())&&com.ourmagic.cooking.ExperimentalTiming.canStir(pot.experimentalHeat,pot.stirred)&&level instanceof net.minecraft.server.level.ServerLevel world&&pot.chef!=null){
                    var owner=world.getServer().getPlayerList().getPlayer(pot.chef);
                    if(owner!=null&&owner.level()==level&&owner.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<64&&com.ourmagic.cooking.CulinaryMagic.spend(owner,4))pot.stir();
                }
                var stage=com.ourmagic.cooking.ExperimentalTiming.stage(pot.experimentalHeat);
                if(previous!=stage&&level instanceof net.minecraft.server.level.ServerLevel server){
                    var cook=pot.chef==null?null:server.getServer().getPlayerList().getPlayer(pot.chef);
                    if(cook!=null&&cook.level()==level&&cook.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<256)
                        cook.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ourmagic.experiment."+stage.name().toLowerCase(java.util.Locale.ROOT)),true);
                    if(stage==com.ourmagic.cooking.ExperimentalTiming.Stage.IDEAL)server.playSound(null,pos,net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,net.minecraft.sounds.SoundSource.BLOCKS,.5F,1.2F);
                    if(stage==com.ourmagic.cooking.ExperimentalTiming.Stage.BURNT)server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,pos.getX()+.5,pos.getY()+.65,pos.getZ()+.5,8,.2,.1,.2,.02);
                }
                if(pot.experimentalHeat%20==0||previous!=stage)pot.sync();else pot.setChanged();
            }
            return;
        }
        if(pot.saltBatch){if(!pot.saltReady()&&CookingHeat.isHeated(level,pos)){pot.saltProgress++;if(pot.saltReady()||pot.saltProgress%20==0)pot.sync();else pot.setChanged();}return;}
        if(pot.portions>0||pot.count()!=3)return;
        SimpleContainer c=new SimpleContainer(pot.inputs.toArray(new ItemStack[0]));
        var match=level.getRecipeManager().getRecipeFor(ModRecipeSerializers.POT_TYPE.get(),c,level);
        if(match.isEmpty()){if(pot.progress!=0||pot.total!=0){pot.reset();pot.setChanged();}return;}
        PotRecipe recipe=match.get();
        if(!pot.recipeId.equals(recipe.getId().toString())||pot.total!=recipe.ticks()){pot.reset();pot.recipeId=recipe.getId().toString();pot.total=recipe.ticks();pot.setChanged();}
        int heat=CookingHeat.units(level,pos);if(heat==0)return;
        if((pot.progress+=heat)>=pot.total){pot.meal=recipe.assemble(c,level.registryAccess());com.ourmagic.cooking.CulinaryMastery.finishAt(level,pos,pot.chef,recipe.getId(),pot.meal,com.ourmagic.cooking.PreparationQuality.bonus(pot.inputs.toArray(new ItemStack[0])));pot.chef=null;pot.portions=recipe.portions();pot.inputs.clear();pot.reset();pot.sync();}
        pot.setChanged();
    }
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putBoolean("Experimental",experimental);tag.putBoolean("Stirred",stirred);tag.putInt("ExperimentalHeat",experimentalHeat);tag.putBoolean("SaltBatch",saltBatch);tag.putInt("SaltProgress",saltProgress);if(chef!=null)tag.putUUID("Chef",chef);ContainerHelper.saveAllItems(tag,inputs);tag.put("Meal",meal.save(new CompoundTag()));tag.putInt("Portions",portions);tag.putInt("Progress",progress);tag.putInt("Total",total);tag.putString("Recipe",recipeId);}
    @Override public void load(CompoundTag tag){super.load(tag);experimental=tag.getBoolean("Experimental");stirred=tag.getBoolean("Stirred");experimentalHeat=experimental?Math.max(0,Math.min(com.ourmagic.cooking.ExperimentalCuisine.BURNT,tag.getInt("ExperimentalHeat"))):0;saltBatch=tag.getBoolean("SaltBatch");saltProgress=saltBatch?Math.max(0,Math.min(600,tag.getInt("SaltProgress"))):0;chef=tag.hasUUID("Chef")?tag.getUUID("Chef"):null;inputs.clear();ContainerHelper.loadAllItems(tag,inputs);meal=ItemStack.of(tag.getCompound("Meal"));portions=meal.isEmpty()?0:Math.max(0,Math.min(16,tag.getInt("Portions")));progress=Math.max(0,tag.getInt("Progress"));total=Math.max(0,tag.getInt("Total"));recipeId=tag.getString("Recipe");}
}
