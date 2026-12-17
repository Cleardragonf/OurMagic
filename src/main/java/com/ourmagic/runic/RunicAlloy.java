package com.ourmagic.runic;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.Map;

/** Explicit catalyst-driven alloy recipes; metal volume is conserved. */
public enum RunicAlloy {
    BRONZE(MoltenMetals.BRONZE,950,Map.of(MoltenMetals.COPPER,432,MoltenMetals.IRON,144),576,Items.FLINT),
    MITHRIL(MoltenMetals.MITHRIL,1250,Map.of(MoltenMetals.IRON,288,MoltenMetals.GOLD,144),432,Items.QUARTZ),
    ARCANITE(MoltenMetals.ARCANITE,1500,Map.of(MoltenMetals.GOLD,288,MoltenMetals.COPPER,144),432,Items.AMETHYST_SHARD),
    EMBERIUM(MoltenMetals.EMBERIUM,1800,Map.of(MoltenMetals.COPPER,288,MoltenMetals.IRON,144),432,Items.BLAZE_POWDER);
    public final MoltenMetals output;
    public final int temperature,amount;
    public final Map<MoltenMetals,Integer> inputs;
    public final Item catalyst;
    RunicAlloy(MoltenMetals output,int temperature,Map<MoltenMetals,Integer> inputs,int amount,Item catalyst){
        this.output=output;this.temperature=temperature;this.inputs=Map.copyOf(inputs);this.amount=amount;this.catalyst=catalyst;
    }
    public static RunicAlloy forCatalyst(Item item){for(var r:values())if(r.catalyst==item)return r;return null;}
}
