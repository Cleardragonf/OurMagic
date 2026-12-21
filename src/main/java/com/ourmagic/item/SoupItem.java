package com.ourmagic.item;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
public final class SoupItem extends Item {
    public SoupItem(Properties properties) { super(properties); }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack,level,entity);
        if (entity instanceof Player player && player.getAbilities().instabuild) return result;
        return new ItemStack(Items.BOWL);
    }
}
