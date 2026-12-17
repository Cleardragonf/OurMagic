package com.ourmagic.runic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.*;
import java.util.*;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.spell.runtime.MagicStatusEffects;

/** Conservative preflight for self buffs, preserving full composed spell behavior. */
public final class RunicEffectAwareness{
    private RunicEffectAwareness(){}
    private static final Map<String,MobEffect> EFFECTS=Map.of("regeneration",MobEffects.REGENERATION,"water_breathing",MobEffects.WATER_BREATHING,"fire_resistance",MobEffects.FIRE_RESISTANCE,"resistance",MobEffects.DAMAGE_RESISTANCE,"absorption",MobEffects.ABSORPTION,"speed",MobEffects.MOVEMENT_SPEED,"jump_boost",MobEffects.JUMP,"slow_falling",MobEffects.SLOW_FALLING);
    private static final Map<String,String> WORDS=Map.ofEntries(Map.entry("regeneration","VYRA VELOR"),Map.entry("water_breathing","VAEL KAEL"),Map.entry("fire_resistance","PHEYEER KAEL"),Map.entry("resistance","THARUN KAEL"),Map.entry("absorption","DRAEV"),Map.entry("speed","RAEVAN"),Map.entry("jump_boost","AELOR"),Map.entry("slow_falling","FALRA"),Map.entry("fallguard","SYRAETH KAEL"),Map.entry("blastguard","THARUN DRAEV"));
    public static boolean known(String effect){return WORDS.containsKey(effect);}
    public static String word(String effect){return WORDS.getOrDefault(effect,"ESSEN");}
    public static boolean active(LivingEntity entity,String effect){
        if(effect.equals("fallguard"))return MagicStatusEffects.hasFallguard(entity);
        if(effect.equals("blastguard"))return MagicStatusEffects.hasBlastguard(entity);
        var type=EFFECTS.get(effect);return type!=null&&entity.hasEffect(type);
    }
    private static boolean sufficient(LivingEntity e,String effect,int amplifier){
        var instance=e.getEffect(EFFECTS.get(effect));return instance!=null&&instance.getAmplifier()>=amplifier&&instance.getDuration()>10;
    }
    public static boolean useful(String recipe,LivingEntity owner){
        if(!SpellRegistry.shapeKey(recipe).equals("self"))return true;
        for(String part:SpellRegistry.payloadParts(recipe)){
            boolean needed=switch(part){
                case "heal"->owner.getHealth()<owner.getMaxHealth();
                case "regenerate"->owner.getHealth()<owner.getMaxHealth()&&!sufficient(owner,"regeneration",1);
                case "bubble"->!sufficient(owner,"water_breathing",0);
                case "fireguard"->owner.isOnFire()||!sufficient(owner,"fire_resistance",0);
                case "fortify"->!sufficient(owner,"resistance",1)||!sufficient(owner,"absorption",1);
                case "agility"->!sufficient(owner,"speed",1)||!sufficient(owner,"jump_boost",1)||!sufficient(owner,"slow_falling",0);
                case "fallguard"->!active(owner,"fallguard")||!sufficient(owner,"slow_falling",0);
                case "blastguard"->!active(owner,"blastguard");
                case "echo"->false; // follows the usefulness of its real payload
                default->true; // unclassified effects retain original behavior
            };
            if(needed)return true;
        }
        return false;
    }
}
