package com.ourmagic.cooking;
/** Optional timing skill; a batch accepts at most one flip and one baste. */
public final class CookingTechnique {
    private CookingTechnique(){}
    public static int flip(int elapsed,int duration){
        if(duration<=0||elapsed<=0||elapsed>=duration)return 0;
        return elapsed*100L>=duration*35L&&elapsed*100L<=duration*65L?1:-1;
    }
    public static boolean baste(int elapsed,int duration){return duration>0&&elapsed*100L>=duration*20L&&elapsed*100L<=duration*80L;}
    public static int modifier(int flip,boolean basted){return Math.max(-1,Math.min(1,flip+(basted?1:0)));}
}
