package com.ourmagic.recipe;

import com.google.gson.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Workstation-only shapeless culinary preparation, not vanilla crafting. */
public final class PreparationRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> ingredients;
    private final ItemStack result;
    public PreparationRecipe(ResourceLocation id, NonNullList<Ingredient> ingredients, ItemStack result) {
        if (ingredients.isEmpty() || ingredients.size() > 9 || result.isEmpty() || result.getCount() > result.getMaxStackSize())
            throw new IllegalArgumentException("Invalid preparation recipe " + id);
        this.id=id; this.ingredients=ingredients; this.result=result.copy();
    }
    /** Returns a unique slot for each ingredient, or null. Does not mutate inventory. */
    public int[] findMatchingSlots(Container inventory) {
        if (inventory.getContainerSize() < 9) return null;
        List<Integer> occupied=new ArrayList<>();
        for(int i=0;i<9;i++) if(!inventory.getItem(i).isEmpty()) occupied.add(i);
        if(occupied.size()!=ingredients.size()) return null;
        int[] slots=new int[ingredients.size()];
        return find(inventory,occupied,new boolean[9],slots,0)?slots:null;
    }
    private boolean find(Container c,List<Integer> occupied,boolean[] used,int[] slots,int index) {
        if(index==ingredients.size()) return true;
        for(int slot:occupied) {
            if(used[slot]||!ingredients.get(index).test(c.getItem(slot)))continue;
            used[slot]=true;slots[index]=slot;
            if(find(c,occupied,used,slots,index+1))return true;
            used[slot]=false;
        }
        return false;
    }
    @Override public boolean matches(Container c,Level level){return findMatchingSlots(c)!=null;}
    @Override public ItemStack assemble(Container c,RegistryAccess access){return result.copy();}
    @Override public ItemStack getResultItem(RegistryAccess access){return result.copy();}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=ingredients.size();}
    @Override public ResourceLocation getId(){return id;}
    @Override public RecipeSerializer<?> getSerializer(){return ModRecipeSerializers.PREPARATION.get();}
    @Override public RecipeType<?> getType(){return ModRecipeSerializers.PREPARATION_TYPE.get();}
    @Override public NonNullList<Ingredient> getIngredients(){return ingredients;}
    @Override public boolean isSpecial(){return true;}
    public static final class Serializer implements RecipeSerializer<PreparationRecipe> {
        @Override public PreparationRecipe fromJson(ResourceLocation id,JsonObject json) {
            JsonArray array=GsonHelper.getAsJsonArray(json,"ingredients");
            if(array.size()<1||array.size()>9)throw new JsonSyntaxException("Expected 1-9 preparation ingredients: "+id);
            NonNullList<Ingredient> ingredients=NonNullList.create();
            for(JsonElement e:array){
                Ingredient in=Ingredient.fromJson(e);
                if(in.isEmpty())throw new JsonSyntaxException("Empty preparation ingredient: "+id);
                ingredients.add(in);
            }
            return new PreparationRecipe(id,ingredients,ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json,"result")));
        }
        @Override public PreparationRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buf){
            int n=buf.readVarInt();
            if(n<1||n>9)throw new IllegalArgumentException("Invalid preparation ingredient count: "+n);
            NonNullList<Ingredient> ingredients=NonNullList.create();
            for(int i=0;i<n;i++)ingredients.add(Ingredient.fromNetwork(buf));
            return new PreparationRecipe(id,ingredients,buf.readItem());
        }
        @Override public void toNetwork(FriendlyByteBuf buf,PreparationRecipe recipe){
            buf.writeVarInt(recipe.ingredients.size());
            for(Ingredient i:recipe.ingredients)i.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
}
