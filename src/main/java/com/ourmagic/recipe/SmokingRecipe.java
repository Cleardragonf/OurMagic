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

public final class SmokingRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;
    private final int count, ticks;
    public int count() { return count; }
    public int ticks() { return ticks; }

    public SmokingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int count, int ticks) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result.copy();
        if (count < 1 || count > 64 || ticks < 1 || ticks > 72000 || !result.isEdible()) throw new IllegalArgumentException("Invalid smoking recipe: " + id);
        this.count = count; this.ticks = ticks;
    }

    @Override public boolean matches(Container input, Level level) {
        return input.getContainerSize() == 1 && ingredient.test(input.getItem(0)) && input.getItem(0).getCount() >= count;
    }
    @Override public ItemStack assemble(Container input, RegistryAccess registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 1 && height >= 1; }
    @Override public ItemStack getResultItem(RegistryAccess registries) { return result.copy(); }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipeSerializers.SMOKING.get(); }
    @Override public RecipeType<?> getType() { return ModRecipeSerializers.SMOKING_TYPE.get(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, ingredient); }
    @Override public ItemStack getToastSymbol() { return new ItemStack(ModItems.SMOKEHOUSE.get()); }
    @Override public boolean isSpecial() { return true; }

    public static final class Serializer implements RecipeSerializer<SmokingRecipe> {
        @Override public SmokingRecipe fromJson(ResourceLocation id, JsonObject json) {
            if (!json.has("ingredient")) throw new JsonSyntaxException("Missing baking ingredient: " + id);
            Ingredient ingredient = Ingredient.fromJson(json.get("ingredient"));
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            if (result.isEmpty() || result.getCount() > result.getMaxStackSize())
                throw new JsonSyntaxException("Invalid smoking recipe result: " + id);
            return new SmokingRecipe(id, ingredient, result, GsonHelper.getAsInt(json, "count", 1), GsonHelper.getAsInt(json, "ticks", 200));
        }
        @Override public SmokingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new SmokingRecipe(id, Ingredient.fromNetwork(buf), buf.readItem(), buf.readVarInt(), buf.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buf, SmokingRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.count);
            buf.writeVarInt(recipe.ticks);
        }
    }
}
