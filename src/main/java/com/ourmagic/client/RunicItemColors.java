package com.ourmagic.client;

import com.ourmagic.runic.MoltenMetals;
import com.ourmagic.runic.RunicAssembly;
import com.ourmagic.runic.RunicSoftMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Palette based on the real NBT composition, never a separately stored cosmetic.
 * Item tinting is intentionally client-only; missing/unassembled NBT is neutral.
 */
public final class RunicItemColors {
    private RunicItemColors() {}

    private static int metal(MoltenMetals metal) {
        return switch (metal) {
            case COPPER -> 0xC77C43;
            case GOLD -> 0xF5CA46;
            case IRON -> 0xC0C6CC;
            case BRONZE -> 0xAE7946;
            case ARCANITE -> 0xA387DB;
            case EMBERIUM -> 0xDE5836;
            case MITHRIL -> 0x8BD6D8;
        };
    }

    private static int soft(RunicSoftMaterial material) {
        return switch (material) {
            case COWHIDE -> 0x91613D;
            case POLAR_BEAR_FUR -> 0xE7ECEB;
            case RABBIT_FUR -> 0xC7AF98;
            case WOLF_HIDE -> 0x8C8986;
            case GOAT_HIDE -> 0xBBA17F;
            case SPIDER_SILK -> 0xD4D6D9;
            case HOGLIN_HIDE -> 0x985448;
            case STRIDER_HIDE -> 0xC56852;
            case PHANTOM_MEMBRANE -> 0x787B9C;
            case FROSTWEAVE -> 0xA7E4F2;
            case EMBERWEAVE -> 0xF48C54;
            case STORMSILK -> 0x9DADD9;
            case VOIDCLOTH -> 0x624B84;
            case ARCANESILK -> 0xC28AE6;
            case LIFEWOVEN -> 0x89BD7C;
            case STONEHIDE -> 0x959487;
            case TIDEWEAVE -> 0x62B7C9;
            case ENDERHIDE -> 0x6555A4;
        };
    }

    public static int component(ItemStack stack, int tint) {
        if (tint != 0 || !stack.hasTag()) return 0xFFFFFF;
        MoltenMetals metal = MoltenMetals.byId(stack.getTag().getString("Material"));
        return metal == null ? 0xFFFFFF : metal(metal);
    }

    public static int fabric(ItemStack stack, int tint) {
        if (tint != 0) return 0xFFFFFF;
        RunicSoftMaterial material = RunicSoftMaterial.read(stack);
        return material == null ? 0xFFFFFF : soft(material);
    }

    public static int equipment(RunicAssembly kind, ItemStack stack, int tint) {
        if (tint != 0 || !kind.valid(stack)) return 0xFFFFFF;
        long red = 0, green = 0, blue = 0, total = 0;
        // Weight each metal by the actual amount cast into this component.
        // This also recursively includes nested sword blade and hilt assemblies.
        for (var piece : kind.pieces(stack)) {
            if (piece.metal() == null) continue;
            int weight = piece.part().amount;
            int rgb = metal(piece.metal());
            red += ((rgb >> 16) & 255) * (long) weight;
            green += ((rgb >> 8) & 255) * (long) weight;
            blue += (rgb & 255) * (long) weight;
            total += weight;
        }
        if (total == 0) return 0xFFFFFF;
        return ((int) (red / total) << 16) | ((int) (green / total) << 8) | (int) (blue / total);
    }
}
