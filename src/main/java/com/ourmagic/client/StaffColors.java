package com.ourmagic.client;

import com.ourmagic.wand.WandData;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Stable material colors, shared by the inventory icon and held model. */
public final class StaffColors {
    private StaffColors() {}

    public static int color(ItemStack stack, int channel) {
        if (channel < 0) return -1;
        WandData data = WandData.read(stack);
        if (channel == 0) {
            List<String> woods = new ArrayList<>();
            if (stack.hasTag()) {
                var list = stack.getTag().getList("OurMagicStaffWoods", 8);
                for (int i = 0; i < list.size(); i++) woods.add(list.getString(i));
            }
            if (woods.isEmpty()) return 0x553322;
            int r=0,g=0,b=0;
            for (String wood : woods) {
                int c = woodColor(wood);
                r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
            }
            return (r/woods.size())<<16 | (g/woods.size())<<8 | b/woods.size();
        }
        List<String> modifiers = new ArrayList<>();
        data.modifiers().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> {
            for (int i=0; i<Math.min(3,e.getValue()); i++) modifiers.add(e.getKey());
        });
        if (channel >= 1 && channel <= 3) return channel <= modifiers.size() ? modifierColor(modifiers.get(channel-1)) : 0xD5AA57;
        if (channel == 4) return modifiers.isEmpty() ? 0xB66DFF : modifierColor(modifiers.get(0));
        return -1;
    }

    private static int woodColor(String key) {
        String wood = key.substring(key.indexOf(':')+1).replace("stripped_", "");
        if (wood.startsWith("dark_oak")) return 0x553322;
        if (wood.startsWith("oak")) return 0xAF8955;
        if (wood.startsWith("spruce")) return 0x795536;
        if (wood.startsWith("birch")) return 0xD8C69A;
        if (wood.startsWith("jungle")) return 0xA97552;
        if (wood.startsWith("acacia")) return 0xC56D39;
        if (wood.startsWith("mangrove")) return 0x913B3C;
        if (wood.startsWith("cherry")) return 0xE7A0AF;
        if (wood.startsWith("crimson")) return 0xA14367;
        if (wood.startsWith("warped")) return 0x379B92;
        return 0x98734D;
    }

    private static int modifierColor(String key) {
        if (key.endsWith("_wood")) return woodColor(key);
        return switch (key) {
            case "hardness" -> 0x55E8F0;
            case "haste" -> 0xF03A31;
            case "focus" -> 0xF1E9DB;
            case "potency" -> 0x62535F;
            case "elasticity" -> 0x8ADB50;
            case "wisdom" -> 0x385DDE;
            case "string" -> 0xD8D6CD;
            case "bone" -> 0xEFE0BE;
            case "rotten_flesh" -> 0xA85C35;
            case "gunpowder" -> 0x555760;
            case "ender_pearl" -> 0x239F91;
            case "spider_eye" -> 0x9D163B;
            case "phantom_membrane" -> 0xB8ACDD;
            default -> 0xD5AA57;
        };
    }
}
