package com.ourmagic.cooking;
public final class KitchenHeatControl {
    private KitchenHeatControl(){}
    // 0: normal (legacy), 1: low/simmer, 2: high/sear.
    public static int normalize(int mode){return mode>=0&&mode<=2?mode:0;}
    public static int units(int mode,long tick){return switch(normalize(mode)){case 1->tick%2==0?1:0;case 2->2;default->1;};}
    public static String label(int mode){return switch(normalize(mode)){case 1->"Low / simmer";case 2->"High / sear";default->"Medium";};}
}
