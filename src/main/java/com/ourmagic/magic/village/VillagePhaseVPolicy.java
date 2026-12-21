package com.ourmagic.magic.village;

/** Pure deterministic Phase V scaling rules, independent of Minecraft runtime. */
public final class VillagePhaseVPolicy {
    private VillagePhaseVPolicy(){}
    public static int defenseRadius(int population){return population<9?0:Math.min(40,12+4*Math.max(0,(population-9)/20));}
    public static int barracks(int population){return population<9?0:(int)Math.min(8,((long)population+19)/20);}
    public static int guards(int population){return population<=0?0:(int)Math.min(32,((long)population+4)/5);}
    public static boolean infrastructureTurn(int turn,boolean urgentHousing,boolean otherProject){return !otherProject||Math.floorMod(turn,urgentHousing?4:2)==0;}
    public enum District { RESIDENTIAL, COMMERCE, AGRICULTURE, MAGIC, DEFENSE }
    public static District district(int dx,int dz){return Math.abs(dx)>=Math.abs(dz)?(dx<0?District.RESIDENTIAL:District.COMMERCE):(dz<0?District.MAGIC:District.AGRICULTURE);}
}
