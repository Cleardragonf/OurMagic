package com.ourmagic.cooking;

/** Heat units advance only while a compatible batch is heated. Independent of Minecraft for local tests. */
public final class ExperimentalTiming {
    private ExperimentalTiming(){}
    public static final int EARLY=120, IDEAL=240, BURNT=340;
    public enum Stage { HEATING, UNDERCOOKED, IDEAL, BURNT }
    public static Stage stage(int heat){return heat<BURNT?(heat<IDEAL?(heat<EARLY?Stage.HEATING:Stage.UNDERCOOKED):Stage.IDEAL):Stage.BURNT;}
    public static boolean canServe(int heat){return heat>=EARLY;}
    public static boolean canStir(int heat,boolean stirred){return !stirred&&heat>=40&&heat<IDEAL;}
    public static boolean ruined(int heat){return stage(heat)!=Stage.IDEAL;}
    public static int advance(int heat,boolean heated,boolean soulFire){int clamped=Math.max(0,Math.min(BURNT,heat));return heated?Math.min(BURNT,clamped+(soulFire?2:1)):clamped;}
}
