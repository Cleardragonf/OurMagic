package com.ourmagic.cooking;

import net.minecraft.world.item.ItemStack;

public final class PreparationQuality {
    private PreparationQuality() {}

    public static boolean prepared(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return false;
        var technique = PreparationIngredients.technique(stack);
        return technique != null && stack.getTag().getBoolean("OurMagicPrepared")
            && technique.name().equals(stack.getTag().getString("OurMagicPreparationTechnique"));
    }

    public static int bonus(ItemStack... ingredients) {
        for (ItemStack ingredient : ingredients) {
            if (prepared(ingredient)) return 1;
        }
        return 0;
    }
}
