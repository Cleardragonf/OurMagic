package com.ourmagic.cooking;

import com.ourmagic.recipe.ModRecipeSerializers;
import com.ourmagic.recipe.PreparationRecipe;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Read-only planning against a snapshot of available kitchen supplies. */
public final class ChefRecipePlanner {
    private ChefRecipePlanner() {}
    public record Allocation(int sourceSlot, int count) {}
    public record Plan(ResourceLocation recipeId, List<Allocation> ingredients, ItemStack output) {}

    public static List<Plan> available(ServerLevel level, List<ItemStack> supplies) {
        List<Plan> plans = new ArrayList<>();
        for (PreparationRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeSerializers.PREPARATION_TYPE.get())) {
            int[] counts = supplies.stream().mapToInt(ItemStack::getCount).toArray();
            int[] chosen = new int[recipe.getIngredients().size()];
            if (!allocate(recipe.getIngredients(), supplies, counts, chosen, 0)) continue;
            Map<Integer,Integer> totals = new TreeMap<>();
            for (int slot : chosen) totals.merge(slot, 1, Integer::sum);
            List<Allocation> allocations = new ArrayList<>();
            totals.forEach((slot,count) -> allocations.add(new Allocation(slot,count)));
            plans.add(new Plan(recipe.getId(), List.copyOf(allocations), recipe.getResultItem(level.registryAccess())));
        }
        plans.sort(Comparator.comparing(p -> p.recipeId().toString()));
        return List.copyOf(plans);
    }

    private static boolean allocate(List<Ingredient> needs, List<ItemStack> supplies, int[] counts, int[] chosen, int index) {
        if (index == needs.size()) return true;
        for (int slot=0; slot<supplies.size(); slot++) {
            if (counts[slot] <= 0 || !needs.get(index).test(supplies.get(slot))) continue;
            counts[slot]--; chosen[index]=slot;
            if (allocate(needs,supplies,counts,chosen,index+1)) return true;
            counts[slot]++;
        }
        return false;
    }
}
