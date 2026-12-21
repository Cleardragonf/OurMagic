package com.ourmagic.item;
import net.minecraft.world.item.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;

public final class MagicalMealItem extends com.ourmagic.cooking.QualityFoodItem {
    private final MobEffect effect;
    private final int duration;
    private final boolean bowl;
    private static final String COOLDOWN="OurMagicMagicalMealUntil";
    public MagicalMealItem(Properties properties,MobEffect effect,int duration,boolean bowl){
        super(properties);this.effect=effect;this.duration=duration;this.bowl=bowl;
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        var quality=com.ourmagic.cooking.CulinaryMastery.quality(stack);
        int effectiveDuration=com.ourmagic.cooking.CulinaryMastery.effectDuration(duration,quality);
        ItemStack result=super.finishUsingItem(stack,level,entity);
        if(!level.isClientSide && entity instanceof Player player && quality!=com.ourmagic.cooking.CulinaryMastery.Quality.RUINED){
            long now=player.getServer().overworld().getGameTime();
            var data=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            if(now>=data.getLong(COOLDOWN)){
                if(!player.hasEffect(effect))player.addEffect(new MobEffectInstance(effect,effectiveDuration,0));
                data.putLong(COOLDOWN,now+Math.max(1200,effectiveDuration));
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG,data);
            }
        }
        return bowl && !(entity instanceof Player p && p.getAbilities().instabuild)?new ItemStack(Items.BOWL):result;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> tooltip,TooltipFlag flag){
        super.appendHoverText(stack,level,tooltip,flag);
        int effectiveDuration=com.ourmagic.cooking.CulinaryMastery.effectDuration(duration,com.ourmagic.cooking.CulinaryMastery.quality(stack));
        if(effectiveDuration==0){tooltip.add(Component.translatable("tooltip.ourmagic.magical_meal_ruined").withStyle(net.minecraft.ChatFormatting.GRAY));return;}
        tooltip.add(Component.translatable("tooltip.ourmagic.magical_meal",effect.getDisplayName(),(effectiveDuration+19)/20));
        tooltip.add(Component.translatable("tooltip.ourmagic.magical_meal_cooldown",Math.max(60,(effectiveDuration+19)/20)));
    }
}
