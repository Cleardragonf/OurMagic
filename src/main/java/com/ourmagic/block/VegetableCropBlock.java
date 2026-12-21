package com.ourmagic.block;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Standard farmland crop with a lazily resolved seed item. */
public final class VegetableCropBlock extends CropBlock {
    private final Supplier<Item> seed;
    public VegetableCropBlock(Properties properties, Supplier<Item> seed) {
        super(properties);
        this.seed = seed;
    }
    @Override protected ItemLike getBaseSeedId() { return seed.get(); }
}
