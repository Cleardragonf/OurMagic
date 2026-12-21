package com.ourmagic.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import com.ourmagic.registry.ModItems;

public final class CuttingRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;

    public CuttingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result.copy();
    }

    @Override public boolean matches(Container input, Level level) {
        return input.getContainerSize() == 1 && ingredient.test(input.getItem(0));
    }
    @Override public ItemStack assemble(Container input, RegistryAccess registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 1 && height >= 1; }
    @Override public ItemStack getResultItem(RegistryAccess registries) { return result.copy(); }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeSerializers.CUTTING.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeSerializers.CUTTING_TYPE.get(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, ingredient); }
    @Override public ItemStack getToastSymbol() { return new ItemStack(ModItems.CUTTING_BOARD.get()); }
    @Override public boolean isSpecial() { return true; }

    public static final class Serializer implements RecipeSerializer<CuttingRecipe> {
        @Override public CuttingRecipe fromJson(ResourceLocation id, JsonObject json) {
            if (!json.has("ingredient")) throw new JsonSyntaxException("Missing cutting ingredient: " + id);
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            if (result.isEmpty() || result.getCount() > result.getMaxStackSize())
                throw new JsonSyntaxException("Invalid cutting recipe result: " + id);
            return new CuttingRecipe(id, ingredient, result);
        }
        @Override public CuttingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new CuttingRecipe(id, Ingredient.fromNetwork(buf), buf.readItem());
        }
        @Override public void toNetwork(FriendlyByteBuf buf, CuttingRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
}
