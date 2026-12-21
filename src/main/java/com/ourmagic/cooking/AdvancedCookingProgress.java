package com.ourmagic.cooking;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import java.util.UUID;

/**
 * Server-side batch state for future oven and smokehouse block entities.
 * Owners must persist this state, reserve ingredients, and atomically
 * transfer output before clearing a completed batch.
 */
public final class AdvancedCookingProgress {
    private ResourceLocation recipe;
    private UUID chef;
    private int elapsed;
    private int duration;

    public boolean active() { return recipe != null; }
    public boolean ready() { return active() && elapsed >= duration; }
    public ResourceLocation recipe() { return recipe; }
    public UUID chef() { return chef; }
    public int elapsed() { return elapsed; }
    public int duration() { return duration; }

    public boolean begin(ResourceLocation recipe, UUID chef, int duration) {
        if (active() || recipe == null || duration <= 0) return false;
        this.recipe = recipe;
        this.chef = chef;
        this.duration = duration;
        this.elapsed = 0;
        return true;
    }

    /** Returns true only when this tick advances progress. */
    public boolean tick(boolean sufficientHeat) {
        if (!active() || ready() || !sufficientHeat) return false;
        elapsed++;
        return true;
    }

    public void clear() {
        recipe = null;
        chef = null;
        elapsed = 0;
        duration = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (active()) {
            tag.putString("Recipe", recipe.toString());
            if (chef != null) tag.putUUID("Chef", chef);
            tag.putInt("Elapsed", elapsed);
            tag.putInt("Duration", duration);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        clear();
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Recipe"));
        int ticks = tag.getInt("Duration");
        if (id == null || tag.getString("Recipe").isEmpty() || ticks <= 0) return;
        begin(id, tag.hasUUID("Chef") ? tag.getUUID("Chef") : null, ticks);
        elapsed = Math.max(0, Math.min(ticks, tag.getInt("Elapsed")));
    }
}
