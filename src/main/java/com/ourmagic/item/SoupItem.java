package com.ourmagic.item;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
public final class SoupItem extends Item {
    public SoupItem(Properties properties) { super(properties); }
    @Override public void appendHoverText(ItemStack stack, Level level, java.util.List<net.minecraft.network.chat.Component> tooltip, TooltipFlag flag){
        super.appendHoverText(stack,level,tooltip,flag);
        var seasoning=com.ourmagic.cooking.MealSeasoning.read(stack);
        if(seasoning!=null)tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.ourmagic.seasoning."+seasoning.name().toLowerCase(java.util.Locale.ROOT)));
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        var seasoning=com.ourmagic.cooking.MealSeasoning.read(stack);
        ItemStack result = super.finishUsingItem(stack,level,entity);
        if(!level.isClientSide && entity instanceof Player consumer && seasoning!=null)seasoning.apply(consumer);
        if (entity instanceof Player player && player.getAbilities().instabuild) return result;
        return new ItemStack(Items.BOWL);
    }
}
