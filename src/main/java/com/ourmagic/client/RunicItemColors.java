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

    // Explicit stable indices shared with the baked model faces.
    public static String[] slots(RunicAssembly kind) {
        return switch (kind) {
            case BLADE -> new String[]{"body", "left_edge", "right_edge", "channel"};
            case HILT -> new String[]{"guard", "core", "pommel", "grip"};
            case SWORD -> new String[]{"blade.body", "blade.left_edge", "blade.right_edge", "blade.channel", "hilt.guard", "hilt.core", "hilt.pommel", "hilt.grip", "focus"};
            case SHIELD -> new String[]{"body", "face", "rim", "boss", "channel", "focus", "grip", "binding"};
            case PICKAXE -> new String[]{"head", "left_tip", "right_tip", "binding", "shaft", "focus", "channel", "grip"};
            case HELMET -> new String[]{"shell", "visor", "neck", "fastener", "channel", "focus", "lining", "padding", "strap"};
            case CHESTPLATE -> new String[]{"front", "back", "left_shoulder", "right_shoulder", "left_arm", "right_arm", "left_elbow", "right_elbow", "reinforcement", "fastener", "channel", "focus", "lining", "padding", "strap"};
            case LEGGINGS -> new String[]{"waist", "left_thigh", "right_thigh", "left_knee", "right_knee", "left_shin", "right_shin", "fastener", "channel", "focus", "lining", "padding", "strap"};
            case AXE -> new String[]{"head","edge","binding","shaft","focus","channel","grip"};
            case SHOVEL -> new String[]{"head","edge","binding","shaft","focus","channel","grip"};
            case HOE -> new String[]{"head","edge","binding","shaft","focus","channel","grip"};
            case DAGGER -> new String[]{"body","left_edge","right_edge","guard","core","pommel","focus","channel","grip"};
            case GREATSWORD -> new String[]{"body","left_edge","right_edge","guard","core","pommel","focus","channel","grip"};
            case WARHAMMER -> new String[]{"head","left_face","right_face","binding","shaft","focus","channel","grip"};
            case SPEAR -> new String[]{"head","point","binding","shaft","focus","channel","grip"};
            case BOW,ARROW -> kind.slots.stream().map(RunicAssembly.Slot::name).toArray(String[]::new);
            case BOOTS -> new String[]{"left_shell", "right_shell", "left_toe", "right_toe", "left_heel", "right_heel", "left_ankle", "right_ankle", "channel", "focus", "lining", "padding", "strap"};
        };
    }

    public static int equipment(RunicAssembly kind, ItemStack stack, int tint) {
        String[] paths = slots(kind);
        if (tint < 0 || tint >= paths.length || !kind.valid(stack)) return 0xFFFFFF;
        return colorForSlot(kind, stack, paths[tint], 0x555555);
    }

    /** Stable texture-atlas index, independent of enum declaration order. */
    public static int materialIndex(RunicAssembly kind, ItemStack stack, String path) {
        if (!kind.valid(stack)) return 25;
        String id = null;
        for (var piece : kind.pieces(stack))
            if (piece.slot().equals(path)) { id = piece.metal().name().toLowerCase(java.util.Locale.ROOT); break; }
        if (id == null) {
            var fabric = kind.softParts(stack).get(path);
            if (fabric != null) id = fabric.id;
        }
        return id == null ? 25 : materialIndex(id);
    }

    public static int materialIndex(String id) {
        return switch(id) {
            case "copper" -> 0;
            case "gold" -> 1;
            case "iron" -> 2;
            case "bronze" -> 3;
            case "arcanite" -> 4;
            case "emberium" -> 5;
            case "mithril" -> 6;
            case "cowhide" -> 7;
            case "polar_bear_fur" -> 8;
            case "rabbit_fur" -> 9;
            case "wolf_hide" -> 10;
            case "goat_hide" -> 11;
            case "spider_silk" -> 12;
            case "hoglin_hide" -> 13;
            case "strider_hide" -> 14;
            case "phantom_membrane" -> 15;
            case "frostweave" -> 16;
            case "emberweave" -> 17;
            case "stormsilk" -> 18;
            case "voidcloth" -> 19;
            case "arcanesilk" -> 20;
            case "lifewoven" -> 21;
            case "stonehide" -> 22;
            case "tideweave" -> 23;
            case "enderhide" -> 24;
            default -> 25;
        };
    }

    public static int colorForSlot(RunicAssembly kind, ItemStack stack, String path, int absent) {
        if (!kind.valid(stack)) return 0xFFFFFF;
        for (var piece : kind.pieces(stack))
            if (piece.slot().equals(path)) return metal(piece.metal());
        var fabric = kind.softParts(stack).get(path);
        // Optional absent padding/strap uses a subdued neutral finish.
        return fabric == null ? absent : soft(fabric);
    }
}
