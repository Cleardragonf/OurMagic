package com.ourmagic.runic;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.world.item.*;
import java.util.*;

/** Canonical, bounded magical grammar. No arbitrary text executes as magic. */
public final class AsuranLanguage {
    private AsuranLanguage(){}
    public enum Role { ELEMENT, ACTION, MODIFIER }
    public enum Word {
        PHEYEER(Role.ELEMENT,"Fire",Items.BLAZE_POWDER,MagicEnergyType.FIRE),
        VAEL(Role.ELEMENT,"Water",Items.PRISMARINE_SHARD,MagicEnergyType.WATER),
        THARUN(Role.ELEMENT,"Earth",Items.FLINT,MagicEnergyType.EARTH),
        SYRAETH(Role.ELEMENT,"Storm",Items.REDSTONE,MagicEnergyType.STORM),
        AETHYR(Role.ELEMENT,"Arcane",Items.AMETHYST_SHARD,MagicEnergyType.ARCANE),
        VYRA(Role.ELEMENT,"Life",Items.GHAST_TEAR,MagicEnergyType.LIFE),
        NOXAR(Role.ELEMENT,"Dark",Items.ECHO_SHARD,MagicEnergyType.DARK),
        VARTH(Role.ACTION,"Strike",Items.IRON_SWORD,null),
        KAEL(Role.ACTION,"Protect",Items.SHIELD,null),
        ZYREN(Role.ACTION,"Burst",Items.GUNPOWDER,null),
        MENDRA(Role.ACTION,"Restore",Items.GOLDEN_CARROT,null),
        DRAEV(Role.ACTION,"Absorb",Items.LAPIS_LAZULI,null),
        ETHRA(Role.ACTION,"Reflect",Items.QUARTZ,null),
        MAGNAR(Role.MODIFIER,"Amplify",Items.GLOWSTONE_DUST,null),
        VELOR(Role.MODIFIER,"Sustain",Items.CLOCK,null);
        public final Role role;public final String meaning;public final Item sample;public final MagicEnergyType element;
        Word(Role role,String meaning,Item sample,MagicEnergyType element){this.role=role;this.meaning=meaning;this.sample=sample;this.element=element;}
        public int tier(){return role==Role.MODIFIER?3:role==Role.ACTION?2:1;}
        public String key(){return "asuran:word:"+name().toLowerCase(Locale.ROOT);}
    }
    public record Expression(Word element,Word action,Word modifier){
        public String text(){return element.name()+(action==null?"":" "+action.name())+(modifier==null?"":" "+modifier.name());}
        public String meaning(){return element.meaning+(action==null?"":" "+action.meaning)+(modifier==null?"":" "+modifier.meaning);}
        public MagicEnergyType energyType(){return element.element;}
        public int tier(){return modifier!=null?3:action!=null?2:1;}
        public int capacity(){return 14+element.name().length()+ (action==null?0:8+action.name().length())+(modifier==null?0:10+modifier.name().length());}
        public int energy(){return capacity()*55;}
        public int strength(){return modifier==Word.MAGNAR?4:action!=null?3:2;}
        public boolean accepts(RunicAssembly kind){
            if(kind==null||kind==RunicAssembly.BLADE||kind==RunicAssembly.HILT)return false;
            if(action==null)return true;
            boolean defense=kind!=RunicAssembly.SWORD&&kind!=RunicAssembly.PICKAXE;
            return switch(action){
                case VARTH,ZYREN -> kind==RunicAssembly.SWORD;
                case KAEL,DRAEV,ETHRA,MENDRA -> defense;
                default -> false;
            };
        }
        public boolean known(ItemStack book){
            for(Word w:new Word[]{element,action,modifier})if(w!=null){
                if(GrimoireKnowledge.stage(book,w.key())<3)return false;
                for(char c:w.name().toCharArray())if(GrimoireKnowledge.stage(book,letterKey(c))<3)return false;
            }
            return true;
        }
    }
    public static String letterKey(char c){return "asuran:letter:"+Character.toUpperCase(c);}
    public static Optional<Expression> parse(String input){
        if(input==null||input.length()>48)return Optional.empty();
        String normalized=input.strip().toUpperCase(Locale.ROOT);
        if(!normalized.matches("[A-Z]+( +[A-Z]+){0,2}"))return Optional.empty();
        String[] tokens=normalized.split(" +");
        try{
            Word e=Word.valueOf(tokens[0]),a=tokens.length>1?Word.valueOf(tokens[1]):null,m=tokens.length>2?Word.valueOf(tokens[2]):null;
            if(e.role!=Role.ELEMENT||a!=null&&a.role!=Role.ACTION||m!=null&&m.role!=Role.MODIFIER)return Optional.empty();
            if(a==Word.MENDRA&&e!=Word.VYRA&&e!=Word.VAEL)return Optional.empty();
            if(a==Word.ETHRA&&e!=Word.AETHYR&&e!=Word.NOXAR&&e!=Word.THARUN)return Optional.empty();
            if(a==Word.DRAEV&&e!=Word.AETHYR&&e!=Word.NOXAR&&e!=Word.VAEL)return Optional.empty();
            if(m==Word.VELOR&&a==Word.ETHRA)return Optional.empty();
            return Optional.of(new Expression(e,a,m));
        }catch(IllegalArgumentException ex){return Optional.empty();}
    }
    public static List<Expression> knownExpressions(ItemStack book,int tier){
        List<Expression> result=new ArrayList<>();
        for(Word e:Word.values())if(e.role==Role.ELEMENT){
            parse(e.name()).filter(x->x.tier()<=tier&&x.known(book)).ifPresent(result::add);
            for(Word a:Word.values())if(a.role==Role.ACTION){
                parse(e.name()+" "+a.name()).filter(x->x.tier()<=tier&&x.known(book)).ifPresent(result::add);
                for(Word m:Word.values())if(m.role==Role.MODIFIER)
                    parse(e.name()+" "+a.name()+" "+m.name()).filter(x->x.tier()<=tier&&x.known(book)).ifPresent(result::add);
            }
        }
        return List.copyOf(result);
    }
    /** Three experiments teach a word and advance its constituent letters. */
    public static boolean study(ItemStack book,Word word){
        int stage=GrimoireKnowledge.stage(book,word.key());
        if(stage>=3||!GrimoireKnowledge.learn(book,word.key(),stage+1))return false;
        for(char c:word.name().toCharArray())GrimoireKnowledge.learn(book,letterKey(c),stage+1);
        return true;
    }
}
