package com.ourmagic.cooking;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Single reserved batch; callers must mark their block entity dirty after mutations. */
public final class BakingBatch {
    private final AdvancedCookingProgress progress = new AdvancedCookingProgress();
    private ItemStack ingredients = ItemStack.EMPTY;
    private ItemStack planned = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int fuel,heatMode;
    public String cycleHeat(){heatMode=(heatMode+1)%3;return KitchenHeatControl.label(heatMode);}
    private UUID outputOwner;
    public UUID owner(){return active()?progress.chef():outputOwner;}
    public static final int MAX_FUEL = 24000;

    public boolean begin(ResourceLocation recipe, UUID chef, ItemStack reserved, ItemStack result, int ticks) {
        if (!output.isEmpty() || !ingredients.isEmpty() || reserved.isEmpty() || result.isEmpty()
                || !result.isEdible() || result.getCount() > result.getMaxStackSize()) return false;
        if (!progress.begin(recipe, chef, ticks)) return false;
        ingredients = reserved.copy();
        planned = result.copy();
        return true;
    }
    public boolean addFuel(int ticks) {
        if (ticks <= 0 || ticks > MAX_FUEL - fuel) return false;
        fuel += ticks;
        return true;
    }
    public int fuel() { return fuel; }
    public boolean available() { return !active() && ingredients.isEmpty() && output.isEmpty(); }
    public ItemStack displayItem(){return (output.isEmpty()?ingredients:output).copyWithCount(1);}
    public ItemStack peekOutput() { return output.copy(); }
    public int elapsed() { return progress.elapsed(); }
    public int duration() { return progress.duration(); }
    public boolean active() { return progress.active(); }
    public boolean tick(Level level, BlockPos pos) {
        if (level.isClientSide || !progress.active() || !output.isEmpty()) return false;
        boolean changed = false;
        if (!progress.ready() && fuel > 0) {
            int units=Math.min(fuel,KitchenHeatControl.units(heatMode,level.getGameTime()));
            for(int i=0;i<units&&!progress.ready();i++){fuel--;progress.tick(true);changed=true;}
        }
        if (progress.ready()) {
            outputOwner=progress.chef();
            output = planned.copy();
            CulinaryMastery.finishAt(level, pos, progress.chef(), progress.recipe(), output);
            planned = ItemStack.EMPTY;
            ingredients = ItemStack.EMPTY;
            progress.clear();
            changed = true;
        }
        return changed;
    }
    public ItemStack takeOutput() {
        ItemStack result = output;
        output = ItemStack.EMPTY;
        outputOwner=null;
        return result;
    }
    public ItemStack cancel() {
        ItemStack refund = ingredients;
        ingredients = ItemStack.EMPTY;
        planned = ItemStack.EMPTY;
        progress.clear();
        return refund;
    }
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("Progress", progress.save());
        tag.put("Ingredients", ingredients.save(new CompoundTag()));
        tag.put("Planned", planned.save(new CompoundTag()));
        tag.put("Output", output.save(new CompoundTag()));
        tag.putInt("Fuel", fuel);tag.putInt("HeatMode",heatMode);
        if(outputOwner!=null)tag.putUUID("OutputOwner",outputOwner);
        return tag;
    }
    public void load(CompoundTag tag) {
        progress.load(tag.getCompound("Progress"));
        ingredients = ItemStack.of(tag.getCompound("Ingredients"));
        planned = ItemStack.of(tag.getCompound("Planned"));
        output = ItemStack.of(tag.getCompound("Output"));
        outputOwner=tag.hasUUID("OutputOwner")?tag.getUUID("OutputOwner"):null;
        fuel = Math.max(0, Math.min(MAX_FUEL, tag.getInt("Fuel")));heatMode=KitchenHeatControl.normalize(tag.getInt("HeatMode"));
        if (!progress.active() || ingredients.isEmpty() || planned.isEmpty() || !output.isEmpty()) {
            progress.clear();
            planned = ItemStack.EMPTY;
        }
    }
}
