package com.ourmagic.item;

import com.ourmagic.cooking.CulinaryMastery;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/** Shares the existing magical meal cooldown; mana is clamped and synced by the server. */
public final class ManaMealItem extends com.ourmagic.cooking.QualityFoodItem {
    private final int mana, duration;
    private final MobEffect effect;
    public ManaMealItem(Properties props,int mana,MobEffect effect,int duration){super(props);this.mana=mana;this.effect=effect;this.duration=duration;}
    private int amount(CulinaryMastery.Quality q){return Math.min(36,CulinaryMastery.effectDuration(mana,q));}
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        var q=CulinaryMastery.quality(stack);ItemStack result=super.finishUsingItem(stack,level,entity);
        if(entity instanceof ServerPlayer player&&q!=CulinaryMastery.Quality.RUINED){
            var data=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            long now=player.getServer().overworld().getGameTime();
            if(now>=data.getLong("OurMagicMagicalMealUntil")){
                var pool=PlayerMana.get(player);pool.setMana((int)Math.min(pool.maxMana(),(long)pool.mana()+amount(q)));ModNetwork.syncMana(player,pool);
                int ticks=CulinaryMastery.effectDuration(duration,q);
                if(effect!=null&&!player.hasEffect(effect))player.addEffect(new MobEffectInstance(effect,ticks,0));
                data.putLong("OurMagicMagicalMealUntil",now+Math.max(1200,ticks));player.getPersistentData().put(Player.PERSISTED_NBT_TAG,data);
            }
        }
        return entity instanceof Player p&&p.getAbilities().instabuild?result:new ItemStack(Items.BOWL);
    }
    @Override public void appendHoverText(ItemStack s,Level level,List<Component> tips,TooltipFlag flag){
        var q=CulinaryMastery.quality(s);if(q==CulinaryMastery.Quality.RUINED){tips.add(Component.translatable("tooltip.ourmagic.magical_meal_ruined"));return;}
        tips.add(Component.translatable("tooltip.ourmagic.mana_meal",amount(q)));
        int ticks=CulinaryMastery.effectDuration(duration,q);
        if(effect!=null)tips.add(Component.translatable("tooltip.ourmagic.magical_meal",effect.getDisplayName(),(ticks+19)/20));
        tips.add(Component.translatable("tooltip.ourmagic.magical_meal_cooldown",Math.max(60,(ticks+19)/20)));
    }
}
