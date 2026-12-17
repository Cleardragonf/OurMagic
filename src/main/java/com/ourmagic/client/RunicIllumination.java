package com.ourmagic.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.inventory.InventoryMenu;

/** Cosmetic light only; these surfaces never change world light or mana. */
public final class RunicIllumination {
    private RunicIllumination() {}
    public static final ResourceLocation ARMOR_ATLAS = new ResourceLocation("ourmagic","textures/models/armor/runic_emissive_atlas.png");
    public static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT;
    public static boolean luminous(int index) {
        return index >= 4 && index <= 6 || index >= 16 && index <= 24;
    }
    public static RenderType itemLayer() {
        return RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS);
    }
    public static RenderType armorLayer() {
        return RenderType.entityTranslucentEmissive(ARMOR_ATLAS);
    }
    public static float intensity(int index, long ticks) {
        double phase = ticks * (index == 18 ? 0.35 : 0.09) + index * 0.71;
        float wave = (float)(0.5 + 0.5*Math.sin(phase));
        return switch(index) {
            case 5,17 -> 0.78f+0.22f*wave;
            case 4,20 -> 0.55f+0.45f*wave;
            case 18 -> 0.35f+0.65f*wave;
            case 6,19,22 -> 0.55f+0.15f*wave;
            default -> 0.65f+0.25f*wave;
        };
    }
}
