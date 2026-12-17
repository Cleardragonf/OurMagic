package com.ourmagic.runic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Bounded flat boolean grammar. NOT binds first, AND before OR; no arbitrary scripts. */
public record AsuranCondition(List<Clause> clauses,List<String> joins){
    public enum Kind { ALWAYS, HEALTH_BELOW, HEALTH_ABOVE, BURNING, SUBMERGED, EFFECT_ACTIVE, MANA_BELOW, MANA_ABOVE }
    public record Clause(Kind kind,int threshold,String effect,boolean negated){}
    public AsuranCondition{clauses=List.copyOf(clauses);joins=List.copyOf(joins);}
    public static final AsuranCondition ALWAYS=new AsuranCondition(List.of(),List.of());
    public Kind kind(){return clauses.isEmpty()?Kind.ALWAYS:clauses.get(0).kind();}
    public int complexity(){return clauses.size();}
    private static final Map<String,String> ALIASES=Map.ofEntries(Map.entry("ifra","if"),Map.entry("vital","health"),Map.entry("nal","below"),Map.entry("suren","above"),Map.entry("pyrath","burning"),Map.entry("sylren","submerged"),Map.entry("en","and"),Map.entry("orun","or"),Map.entry("neth","not"),Map.entry("maer","mana"),Map.entry("essen","effect"));
    public static AsuranCondition parse(String suffix){
        String s=suffix.toLowerCase(Locale.ROOT).strip();if(s.isEmpty())return ALWAYS;
        var a=Arrays.stream(s.split(" +")).map(t->ALIASES.getOrDefault(t,t)).toList();
        if(!a.get(0).equals("if"))return null;
        List<Clause> clauses=new ArrayList<>();List<String> joins=new ArrayList<>();int i=1;
        while(i<a.size()){
            if(clauses.size()>=3)return null;
            boolean neg=a.get(i).equals("not");if(neg&&++i>=a.size())return null;
            String term=a.get(i++);Kind kind;int n=0;String effect="";
            switch(term){
                case "burning"->kind=Kind.BURNING;
                case "submerged"->kind=Kind.SUBMERGED;
                case "health","mana"->{
                    if(i+1>=a.size())return null;String cmp=a.get(i++),num=a.get(i++);
                    if(!num.matches("[0-9]{1,2}%?"))return null;
                    n=Integer.parseInt(num.replace("%",""));if(n<1||n>99)return null;
                    if(!cmp.equals("below")&&!cmp.equals("above"))return null;
                    kind=term.equals("health")?(cmp.equals("below")?Kind.HEALTH_BELOW:Kind.HEALTH_ABOVE):(cmp.equals("below")?Kind.MANA_BELOW:Kind.MANA_ABOVE);
                }
                case "effect"->{
                    if(i>=a.size())return null;effect=a.get(i++);if(!RunicEffectAwareness.known(effect))return null;
                    kind=Kind.EFFECT_ACTIVE;
                }
                default->{return null;}
            }
            clauses.add(new Clause(kind,n,effect,neg));
            if(i==a.size())break;
            String join=a.get(i++);if(!join.equals("and")&&!join.equals("or")||i==a.size())return null;joins.add(join);
        }
        return clauses.isEmpty()?null:new AsuranCondition(clauses,joins);
    }
    public boolean matches(ServerPlayer p,ItemStack stack,AsuranSpellRecipe recipe){
        if(clauses.isEmpty())return true;
        boolean any=false,group=true;
        for(int i=0;i<clauses.size();i++){
            if(i>0&&joins.get(i-1).equals("or")){any|=group;group=true;}
            var c=clauses.get(i);
            boolean value=switch(c.kind()){
                case HEALTH_BELOW->p.getHealth()*100<p.getMaxHealth()*c.threshold();
                case HEALTH_ABOVE->p.getHealth()*100>p.getMaxHealth()*c.threshold();
                case BURNING->p.isOnFire();
                case SUBMERGED->p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
                case EFFECT_ACTIVE->RunicEffectAwareness.active(p,c.effect());
                case MANA_BELOW->RunicInscriptions.charge(stack,recipe.element())*100L<RunicInscriptions.maxCharge(stack,recipe.element())*(long)c.threshold();
                case MANA_ABOVE->RunicInscriptions.charge(stack,recipe.element())*100L>RunicInscriptions.maxCharge(stack,recipe.element())*(long)c.threshold();
                default->true;
            };
            group&=c.negated()?!value:value;
        }
        return any||group;
    }
    private String clauseText(Clause c,boolean glyph){
        String body=switch(c.kind()){
            case HEALTH_BELOW->glyph?"VITAL NAL "+number(c.threshold()):"health below "+c.threshold();
            case HEALTH_ABOVE->glyph?"VITAL SUREN "+number(c.threshold()):"health above "+c.threshold();
            case MANA_BELOW->glyph?"MAER NAL "+number(c.threshold()):"mana below "+c.threshold();
            case MANA_ABOVE->glyph?"MAER SUREN "+number(c.threshold()):"mana above "+c.threshold();
            case BURNING->glyph?"PYRATH":"burning";
            case SUBMERGED->glyph?"SYLREN":"submerged";
            case EFFECT_ACTIVE->glyph?"ESSEN "+RunicEffectAwareness.word(c.effect()):"effect "+c.effect();
            default->"";
        };
        return (c.negated()?(glyph?"NETH ":"not "):"")+body;
    }
    private String render(boolean glyph){
        if(clauses.isEmpty())return "";
        StringBuilder b=new StringBuilder(glyph?" IFRA ":" if ");
        for(int i=0;i<clauses.size();i++){if(i>0)b.append(glyph?(joins.get(i-1).equals("and")?" EN ":" ORUN "):" "+joins.get(i-1)+" ");b.append(clauseText(clauses.get(i),glyph));}
        return b.toString();
    }
    public String suffix(){return render(false);}
    public String glyphs(){return render(true);}
    private static String number(int n){String[] d={"ZUN","EN","DU","TRI","KAR","PEN","SES","SEP","OKT","NON"};return Integer.toString(n).chars().mapToObj(c->d[c-'0']).collect(java.util.stream.Collectors.joining(" "));}
    public List<String> terms(){
        Set<String> result=new LinkedHashSet<>();if(clauses.isEmpty())return List.of();
        result.add("condition:if");for(String j:joins)result.add("condition:"+j);
        for(var c:clauses){
            if(c.negated())result.add("condition:not");
            switch(c.kind()){
                case HEALTH_BELOW,HEALTH_ABOVE,MANA_BELOW,MANA_ABOVE->{
                    result.add("condition:"+(c.kind()==Kind.HEALTH_BELOW||c.kind()==Kind.HEALTH_ABOVE?"health":"mana"));
                    result.add("condition:"+(c.kind()==Kind.HEALTH_BELOW||c.kind()==Kind.MANA_BELOW?"below":"above"));result.add("condition:numbers");
                }
                case EFFECT_ACTIVE->{result.add("condition:effect");result.add("effect:"+c.effect());}
                case BURNING->result.add("condition:burning");
                case SUBMERGED->result.add("condition:submerged");
                default->{}
            }
        }
        return List.copyOf(result);
    }
}
