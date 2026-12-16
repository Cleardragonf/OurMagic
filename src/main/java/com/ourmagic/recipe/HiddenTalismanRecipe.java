package com.ourmagic.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** A manually craftable recipe, excluded from the vanilla recipe book and ordinary recipe viewers. */
public final class HiddenTalismanRecipe extends CustomRecipe {
    private final ShapedRecipe delegate;
    public HiddenTalismanRecipe(ShapedRecipe delegate){
        super(delegate.getId(),delegate.category());
        this.delegate=delegate;
    }
    @Override public boolean matches(CraftingContainer grid,Level level){return delegate.matches(grid,level);}
    @Override public ItemStack assemble(CraftingContainer grid,RegistryAccess access){return delegate.assemble(grid,access);}
    @Override public boolean canCraftInDimensions(int w,int h){return delegate.canCraftInDimensions(w,h);}
    @Override public ItemStack getResultItem(RegistryAccess access){return delegate.getResultItem(access);}
    @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid){return delegate.getRemainingItems(grid);}
    @Override public boolean isSpecial(){return true;}
    @Override public NonNullList<Ingredient> getIngredients(){return NonNullList.create();}
    /** Only the research interface and server experiment code use the actual pattern. */
    public NonNullList<Ingredient> researchIngredients(){return delegate.getIngredients();}
    public static NonNullList<Ingredient> researchIngredients(net.minecraft.world.item.crafting.Recipe<?> recipe){
        return recipe instanceof HiddenTalismanRecipe hidden?hidden.researchIngredients():recipe.getIngredients();
    }
    @Override public RecipeSerializer<?> getSerializer(){return ModRecipeSerializers.HIDDEN_TALISMAN.get();}
    public static final class Serializer implements RecipeSerializer<HiddenTalismanRecipe>{
        @Override public HiddenTalismanRecipe fromJson(ResourceLocation id,JsonObject json){
            return new HiddenTalismanRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id,json));
        }
        @Override public HiddenTalismanRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buffer){
            ShapedRecipe recipe=RecipeSerializer.SHAPED_RECIPE.fromNetwork(id,buffer);
            return recipe==null?null:new HiddenTalismanRecipe(recipe);
        }
        @Override public void toNetwork(FriendlyByteBuf buffer,HiddenTalismanRecipe recipe){
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer,recipe.delegate);
        }
    }
}
