package com.ourmagic.runic;

/** Central material definitions shared by all equipment categories. */
public record RunicMaterialStats(int durability,int hardness,int sharpness,int protection,
                                 int weight,int conductivity,int capacity,int efficiency,int stability,String affinity) {
    public static RunicMaterialStats of(MoltenMetals metal) {
        return switch(metal) {
            case COPPER -> new RunicMaterialStats(140,3,4,4,5,8,5,5,5,"storm");
            case GOLD -> new RunicMaterialStats(90,2,2,2,8,9,8,9,4,"arcane");
            case IRON -> new RunicMaterialStats(300,6,6,6,6,3,3,4,8,"earth");
            case BRONZE -> new RunicMaterialStats(420,7,7,7,6,4,4,5,8,"earth");
            case ARCANITE -> new RunicMaterialStats(220,4,4,5,4,10,10,9,7,"arcane");
            case EMBERIUM -> new RunicMaterialStats(580,8,8,7,6,7,6,6,8,"fire");
            case MITHRIL -> new RunicMaterialStats(620,7,8,8,3,8,7,8,9,"arcane");
        };
    }
    public static RunicMaterialStats from(net.minecraft.world.item.ItemStack stack) {
        if(!stack.hasTag())return null;
        var m=MoltenMetals.byId(stack.getTag().getString("Material"));
        return m==null?null:of(m);
    }
}
