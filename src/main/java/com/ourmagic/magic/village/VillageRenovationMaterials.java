package com.ourmagic.magic.village;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Renovation-only material accounting. No world mutations or vanilla item drops. */
public final class VillageRenovationMaterials {
    private VillageRenovationMaterials() {}
    private static final java.util.Map<VillageDevelopmentData.ProjectType,java.util.List<Budget>> SUFFIXES=
        new java.util.EnumMap<>(VillageDevelopmentData.ProjectType.class);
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
    public static synchronized Budget remaining(VillageDevelopmentData.HousingUpgrade upgrade,int completed) {
        if(VillageDevelopmentData.nextHousingUpgrade(upgrade.existing())!=upgrade.target())
            return new Budget(new Cost(0,0),new Cost(0,0));
        var suffix=SUFFIXES.computeIfAbsent(upgrade.existing(),type->buildSuffixes(VillageRenovationPlan.changes(upgrade)));
        return suffix.get(Math.min(Math.max(0,completed),suffix.size()-1));
    }
    /** The peak running deficit of a suffix is max(placement, placement - salvage + next peak). */
    private static java.util.List<Budget> buildSuffixes(java.util.List<VillageRenovationPlan.Change> changes) {
        var result=new Budget[changes.size()+1];
        result[changes.size()]=new Budget(new Cost(0,0),new Cost(0,0));
        for(int i=changes.size()-1;i>=0;i--) {
            var cost=placement(changes.get(i));var salvage=salvage(changes.get(i));var next=result[i+1];
            int wood=Math.max(cost.wood(),cost.wood()-salvage.wood()+next.required().wood());
            int stone=Math.max(cost.stone(),cost.stone()-salvage.stone()+next.required().stone());
            result[i]=new Budget(new Cost(wood,stone),salvage.plus(next.recovered()));
        }
        return java.util.List.of(result);
    }
}
