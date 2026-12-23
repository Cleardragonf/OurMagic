package com.ourmagic.cooking;

import com.ourmagic.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public enum MealSeasoning {
    BASIL, ROSEMARY, MINT, GARLIC, GINGER, CHILI;
    public static final String KEY="OurMagicSeasoning";
    public static boolean isCompatible(ItemStack meal){
        return meal.is(ModItems.HEARTY_MUSHROOM_STEW.get())||meal.is(ModItems.HARVEST_STEW.get())||meal.is(ModItems.CREAMY_POTATO_SOUP.get())||meal.is(ModItems.ROASTED_CHICKEN_STEW.get());
    }
    public static MealSeasoning fromIngredient(ItemStack s){
        if(s.is(ModItems.DRIED_BASIL.get())||s.is(ModItems.GROUND_BASIL.get()))return BASIL;
        if(s.is(ModItems.DRIED_ROSEMARY.get())||s.is(ModItems.GROUND_ROSEMARY.get()))return ROSEMARY;
        if(s.is(ModItems.DRIED_MINT.get())||s.is(ModItems.GROUND_MINT.get()))return MINT;
        if(s.is(ModItems.DRIED_GARLIC.get())||s.is(ModItems.GARLIC_POWDER.get()))return GARLIC;
        if(s.is(ModItems.DRIED_GINGER.get())||s.is(ModItems.GROUND_GINGER.get()))return GINGER;
        if(s.is(ModItems.DRIED_CHILI_PEPPER.get())||s.is(ModItems.CHILI_POWDER.get()))return CHILI;
        return null;
    }
    public static MealSeasoning read(ItemStack s){
        if(!s.hasTag())return null;
        try{return valueOf(s.getTag().getString(KEY));}catch(IllegalArgumentException e){return null;}
    }
    public void write(ItemStack s){s.getOrCreateTag().putString(KEY,name());}
    public void apply(Player p){apply(p,CulinaryMastery.Quality.NORMAL);}
    public void apply(Player p,CulinaryMastery.Quality quality){
        if(quality==CulinaryMastery.Quality.RUINED)return;
        switch(this){
            case BASIL -> {} 
            case ROSEMARY -> p.addEffect(new MobEffectInstance(MobEffects.SATURATION,2,0));
            case MINT -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,CulinaryMastery.effectDuration(600,quality),0));
            case GARLIC -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,CulinaryMastery.effectDuration(300,quality),0));
            case GINGER -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,CulinaryMastery.effectDuration(100,quality),0));
            case CHILI -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,CulinaryMastery.effectDuration(300,quality),0));
        }
        if(this==BASIL)p.getFoodData().setSaturation(Math.min(p.getFoodData().getFoodLevel(),p.getFoodData().getSaturationLevel()+2F));
    }
}
