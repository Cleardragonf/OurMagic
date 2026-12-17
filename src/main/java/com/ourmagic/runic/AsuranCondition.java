package com.ourmagic.runic;

import net.minecraft.server.level.ServerPlayer;
import java.util.Locale;

/** Bounded conditional grammar, not a general purpose scripting language. */
public record AsuranCondition(Kind kind,int threshold){
    public enum Kind { ALWAYS, HEALTH_BELOW, HEALTH_ABOVE, BURNING, SUBMERGED }
    public static final AsuranCondition ALWAYS=new AsuranCondition(Kind.ALWAYS,0);
    public static AsuranCondition parse(String suffix){
        String s=suffix.toLowerCase(Locale.ROOT).strip().replaceAll(" +"," ");
        if(s.isEmpty())return ALWAYS;
        if(s.equals("if burning")||s.equals("ifra pyrath"))return new AsuranCondition(Kind.BURNING,0);
        if(s.equals("if submerged")||s.equals("ifra sylren"))return new AsuranCondition(Kind.SUBMERGED,0);
        String[] a=s.split(" ");
        if(a.length!=4||!(a[0].equals("if")||a[0].equals("ifra"))||!(a[1].equals("health")||a[1].equals("vital")))return null;
        Kind kind=switch(a[2]){case "below","nal"->Kind.HEALTH_BELOW;case "above","suren"->Kind.HEALTH_ABOVE;default->null;};
        if(kind==null||!a[3].matches("[0-9]{1,2}%?"))return null;
        int n=Integer.parseInt(a[3].replace("%",""));return n>=1&&n<=99?new AsuranCondition(kind,n):null;
    }
    public boolean matches(ServerPlayer p){
        return switch(kind){
            case ALWAYS->true;
            case HEALTH_BELOW->p.getHealth()*100<p.getMaxHealth()*threshold;
            case HEALTH_ABOVE->p.getHealth()*100>p.getMaxHealth()*threshold;
            case BURNING->p.isOnFire();
            case SUBMERGED->p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        };
    }
    public String suffix(){return switch(kind){
        case ALWAYS->"";
        case HEALTH_BELOW->" if health below "+threshold;
        case HEALTH_ABOVE->" if health above "+threshold;
        case BURNING->" if burning";
        case SUBMERGED->" if submerged";
    };}
    public String glyphs(){return switch(kind){
        case ALWAYS->"";
        case HEALTH_BELOW->" IFRA VITAL NAL "+number(threshold);
        case HEALTH_ABOVE->" IFRA VITAL SUREN "+number(threshold);
        case BURNING->" IFRA PYRATH";
        case SUBMERGED->" IFRA SYLREN";
    };}
    // Alphabet-only number words, each digit distinct; existing font has no digit glyphs.
    private static String number(int n){
        String[] digits={"ZUN","EN","DU","TRI","KAR","PEN","SES","SEP","OKT","NON"};
        return Integer.toString(n).chars().mapToObj(c->digits[c-'0']).collect(java.util.stream.Collectors.joining(" "));
    }
    public java.util.List<String> terms(){return switch(kind){
        case ALWAYS->java.util.List.of();
        case HEALTH_BELOW->java.util.List.of("condition:if","condition:health","condition:below","condition:numbers");
        case HEALTH_ABOVE->java.util.List.of("condition:if","condition:health","condition:above","condition:numbers");
        case BURNING->java.util.List.of("condition:if","condition:burning");
        case SUBMERGED->java.util.List.of("condition:if","condition:submerged");
    };}
}
