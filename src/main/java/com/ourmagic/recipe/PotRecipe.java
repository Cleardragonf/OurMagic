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
public final class PotRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    private final int ticks, portions;
    public PotRecipe(ResourceLocation id, NonNullList<Ingredient> ingredients, ItemStack result, int ticks, int portions) {
        this.id=id; this.ingredients=ingredients; this.result=result.copy(); this.ticks=ticks; this.portions=portions;
    }
    public int ticks(){return ticks;}
    public int portions(){return portions;}
    @Override public boolean matches(Container c, Level level){
        if(c.getContainerSize()!=3) return false;
        for(int a=0;a<3;a++) for(int b=0;b<3;b++) if(a!=b){
            int d=3-a-b;
            if(ingredients.get(0).test(c.getItem(a)) && ingredients.get(1).test(c.getItem(b)) && ingredients.get(2).test(c.getItem(d))) return true;
        }
        return false;
    }
    @Override public ItemStack assemble(Container c, RegistryAccess access){return result.copy();}
    @Override public ItemStack getResultItem(RegistryAccess access){return result.copy();}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=3;}
    @Override public ResourceLocation getId(){return id;}
    @Override public RecipeSerializer<?> getSerializer(){return ModRecipeSerializers.POT.get();}
    @Override public RecipeType<?> getType(){return ModRecipeSerializers.POT_TYPE.get();}
    @Override public NonNullList<Ingredient> getIngredients(){return ingredients;}
    @Override public ItemStack getToastSymbol(){return new ItemStack(com.ourmagic.registry.ModItems.COOKING_POT.get());}
    @Override public boolean isSpecial(){return true;}
    public static final class Serializer implements RecipeSerializer<PotRecipe>{
        @Override public PotRecipe fromJson(ResourceLocation id,JsonObject json){
            JsonArray array=GsonHelper.getAsJsonArray(json,"ingredients");
            if(array.size()!=3) throw new JsonSyntaxException("Pot recipes require three ingredients");
            NonNullList<Ingredient> list=NonNullList.create();
            for(JsonElement e:array) list.add(Ingredient.fromJson(e));
            ItemStack result=ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json,"result"));
            int ticks=GsonHelper.getAsInt(json,"cookingtime",200), portions=GsonHelper.getAsInt(json,"portions",2);
            if(result.isEmpty()||result.getCount()!=1||ticks<1||ticks>72000||portions<1||portions>16) throw new JsonSyntaxException("Invalid pot recipe");
            return new PotRecipe(id,list,result,ticks,portions);
        }
        @Override public PotRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buf){
            NonNullList<Ingredient> list=NonNullList.create();
            for(int i=0;i<3;i++)list.add(Ingredient.fromNetwork(buf));
            return new PotRecipe(id,list,buf.readItem(),buf.readVarInt(),buf.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buf,PotRecipe recipe){
            for(Ingredient i:recipe.ingredients)i.toNetwork(buf);
            buf.writeItem(recipe.result);buf.writeVarInt(recipe.ticks);buf.writeVarInt(recipe.portions);
        }
    }
}
