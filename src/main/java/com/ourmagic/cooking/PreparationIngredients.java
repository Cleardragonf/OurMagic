package com.ourmagic.cooking;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class PreparationIngredients {
    private PreparationIngredients() {}

    public static PreparationTechnique technique(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT)
            || stack.is(Items.APPLE) || stack.is(Items.MELON_SLICE))
            return PreparationTechnique.CHOP;
        if (stack.is(Items.BEEF) || stack.is(Items.PORKCHOP) || stack.is(Items.CHICKEN)
            || stack.is(Items.MUTTON) || stack.is(Items.RABBIT) || stack.is(Items.COD)
            || stack.is(Items.SALMON)) return PreparationTechnique.SLICE;
        if (stack.is(Items.WHEAT) || stack.is(Items.COCOA_BEANS) || stack.is(Items.DRIED_KELP))
            return PreparationTechnique.CRUSH;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null && id.getNamespace().equals("ourmagic")) {
            if (id.getPath().equals("dough")) return PreparationTechnique.KNEAD;
            if (id.getPath().equals("batter")) return PreparationTechnique.MIX;
        }
        return null;
    }
}
