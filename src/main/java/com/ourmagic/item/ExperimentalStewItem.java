package com.ourmagic.item;
import com.ourmagic.cooking.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class ExperimentalStewItem extends QualityFoodItem {
    public ExperimentalStewItem(Properties p){super(p);}
    @Override public FoodProperties getFoodProperties(ItemStack stack,LivingEntity entity){
        var tag=stack.getTag();int hunger=tag!=null&&tag.getBoolean("ExperimentalProtein")?8:6;
        float saturation=tag!=null&&tag.getBoolean("ExperimentalRich")?.8F:.55F;
        return adjusted(stack,new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation).build());
    }
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> tooltip,TooltipFlag flag){
        if(s.hasTag()){
            tooltip.add(ExperimentalCuisine.ingredientNames(s.getTag().getList(ExperimentalCuisine.INGREDIENTS,8)));
            String outcome=s.getTag().getString("ExperimentalOutcome");
            if(outcome.equals("UNDERCOOKED")||outcome.equals("BURNT"))tooltip.add(Component.translatable("tooltip.ourmagic.experiment."+outcome.toLowerCase(java.util.Locale.ROOT)));
        }
        MealSeasoning seasoning=MealSeasoning.read(s);if(seasoning!=null&&CulinaryMastery.quality(s)!=CulinaryMastery.Quality.RUINED)tooltip.add(Component.translatable("tooltip.ourmagic.seasoning."+seasoning.name().toLowerCase(java.util.Locale.ROOT)));
    }
    @Override public ItemStack finishUsingItem(ItemStack s,Level l,LivingEntity entity){
        var seasoning=MealSeasoning.read(s);var quality=CulinaryMastery.quality(s);ItemStack result=super.finishUsingItem(s,l,entity);
        if(!l.isClientSide&&entity instanceof Player player&&seasoning!=null)seasoning.apply(player,quality);
        return entity instanceof Player p&&p.getAbilities().instabuild?result:new ItemStack(Items.BOWL);
    }
}
