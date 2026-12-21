package com.ourmagic.magic.village;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Renovation-only material accounting. No world mutations or vanilla item drops. */
public final class VillageRenovationMaterials {
    private VillageRenovationMaterials() {}
    public record Cost(int wood,int stone) {
        public Cost plus(Cost other) { return new Cost(wood+other.wood,stone+other.stone); }
    }
    public record Budget(Cost required,Cost recovered) {}
    private static Cost material(BlockState state) {
        if(state.is(Blocks.OAK_PLANKS)||state.is(Blocks.OAK_STAIRS))return new Cost(1,0);
        if(state.is(Blocks.COBBLESTONE))return new Cost(0,1);
        return new Cost(0,0);
    }
    public static Cost placement(VillageRenovationPlan.Change change) {
        return material(change.replacement());
    }
    public static Cost salvage(VillageRenovationPlan.Change change) {
        return material(change.expected());
    }
    /** Reserve the maximum running deficit; salvage cannot fund earlier operations. */
    public static Budget budget(VillageDevelopmentData.HousingUpgrade upgrade) {
        return remaining(upgrade,0);
    }
    public static Budget remaining(VillageDevelopmentData.HousingUpgrade upgrade,int completed) {
        int wood=0,stone=0,peakWood=0,peakStone=0;
        Cost recovered=new Cost(0,0);
        var changes=VillageRenovationPlan.changes(upgrade);
        for(var change:changes.subList(Math.min(Math.max(0,completed),changes.size()),changes.size())) {
            Cost cost=placement(change), salvage=salvage(change);
            wood+=cost.wood();stone+=cost.stone();
            peakWood=Math.max(peakWood,wood);peakStone=Math.max(peakStone,stone);
            wood-=salvage.wood();stone-=salvage.stone();
            recovered=recovered.plus(salvage);
        }
        return new Budget(new Cost(peakWood,peakStone),recovered);
    }
}
