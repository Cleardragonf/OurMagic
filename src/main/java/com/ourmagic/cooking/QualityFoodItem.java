package com.ourmagic.cooking;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class QualityFoodItem extends Item {
    public QualityFoodItem(Properties properties){super(properties);}
    public static FoodProperties adjusted(ItemStack stack,FoodProperties base){
        if(base==null)return null;
        var quality=CulinaryMastery.quality(stack);
        if(quality==CulinaryMastery.Quality.NORMAL)return base;
        double hunger=switch(quality){case RUINED->.25;case FINE->1.10;case EXCELLENT->1.25;case MASTERWORK->1.40;default->1;};
        double saturation=switch(quality){case RUINED->.10;case FINE->1.15;case EXCELLENT->1.35;case MASTERWORK->1.60;default->1;};
        int nutrition=Math.min(20,Math.max(1,(int)Math.round(base.getNutrition()*hunger)));
        float modifier=(float)(Math.min(20,base.getNutrition()*base.getSaturationModifier()*2*saturation)/(2*nutrition));
        var builder=new FoodProperties.Builder().nutrition(nutrition).saturationMod(modifier);
        if(base.isMeat())builder.meat();
        if(base.canAlwaysEat())builder.alwaysEat();
        if(base.isFastFood())builder.fast();
        if(quality!=CulinaryMastery.Quality.RUINED)
            for(var effect:base.getEffects())builder.effect(()->new net.minecraft.world.effect.MobEffectInstance(effect.getFirst()),effect.getSecond());
        return builder.build();
    }
    @Override public FoodProperties getFoodProperties(ItemStack stack,LivingEntity entity){
        return adjusted(stack,super.getFoodProperties(stack,entity));
    }
}
