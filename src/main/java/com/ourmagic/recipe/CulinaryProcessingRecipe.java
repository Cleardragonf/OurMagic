package com.ourmagic.recipe;
import com.google.gson.*;
import net.minecraft.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class CulinaryProcessingRecipe implements Recipe<Container> {
    public enum Station { MILL, MORTAR, MIXER, CROCK }
    private final ResourceLocation id;
    private final Station station;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    private final int ticks;
    public CulinaryProcessingRecipe(ResourceLocation id,Station station,NonNullList<Ingredient> ingredients,ItemStack result,int ticks){
        if(ingredients.isEmpty()||ingredients.size()>3||result.isEmpty()||result.getCount()>result.getMaxStackSize()||ticks<1||ticks>72000)throw new IllegalArgumentException("Invalid culinary processing recipe "+id);
        this.id=id;this.station=station;this.ingredients=ingredients;this.result=result.copy();this.ticks=ticks;
    }
    public Station station(){return station;}
    public int ticks(){return ticks;}
    public boolean allows(ItemStack stack){return ingredients.stream().anyMatch(i->i.test(stack));}
    @Override public boolean matches(Container c,Level l){if(c.getContainerSize()!=3)return false;int n=0;for(int i=0;i<3;i++)if(!c.getItem(i).isEmpty())n++;return n==ingredients.size()&&match(c,0,0);}
    private boolean match(Container c,int n,int used){if(n==ingredients.size())return true;for(int i=0;i<3;i++)if((used&(1<<i))==0&&!c.getItem(i).isEmpty()&&ingredients.get(n).test(c.getItem(i))&&match(c,n+1,used|(1<<i)))return true;return false;}
    @Override public ItemStack assemble(Container c,RegistryAccess a){return result.copy();}
    @Override public ItemStack getResultItem(RegistryAccess a){return result.copy();}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=ingredients.size();}
    @Override public ResourceLocation getId(){return id;}
    @Override public RecipeSerializer<?> getSerializer(){return ModRecipeSerializers.CULINARY_PROCESSING.get();}
    @Override public RecipeType<?> getType(){return ModRecipeSerializers.CULINARY_PROCESSING_TYPE.get();}
    @Override public NonNullList<Ingredient> getIngredients(){return ingredients;}
    @Override public boolean isSpecial(){return true;}
    public static final class Serializer implements RecipeSerializer<CulinaryProcessingRecipe>{
        @Override public CulinaryProcessingRecipe fromJson(ResourceLocation id,JsonObject j){var ingredients=NonNullList.<Ingredient>create();for(JsonElement e:GsonHelper.getAsJsonArray(j,"ingredients")){Ingredient i=Ingredient.fromJson(e);if(i.isEmpty())throw new JsonSyntaxException("Empty ingredient "+id);ingredients.add(i);}return new CulinaryProcessingRecipe(id,Station.valueOf(GsonHelper.getAsString(j,"station").toUpperCase(java.util.Locale.ROOT)),ingredients,ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(j,"result")),GsonHelper.getAsInt(j,"time"));}
        @Override public CulinaryProcessingRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf b){Station station=b.readEnum(Station.class);int size=b.readVarInt();if(size<1||size>3)throw new IllegalArgumentException("Invalid ingredient count");var list=NonNullList.<Ingredient>create();for(int i=0;i<size;i++)list.add(Ingredient.fromNetwork(b));return new CulinaryProcessingRecipe(id,station,list,b.readItem(),b.readVarInt());}
        @Override public void toNetwork(FriendlyByteBuf b,CulinaryProcessingRecipe r){b.writeEnum(r.station);b.writeVarInt(r.ingredients.size());for(Ingredient i:r.ingredients)i.toNetwork(b);b.writeItem(r.result);b.writeVarInt(r.ticks);}
    }
}
