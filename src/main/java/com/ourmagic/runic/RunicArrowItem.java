package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.network.chat.Component;
import java.util.List;

public final class RunicArrowItem extends ArrowItem {
    public RunicArrowItem(Properties p){super(p);}
    @Override public AbstractArrow createArrow(Level level,ItemStack stack,LivingEntity shooter){
        return new RunicArrowEntity(level,shooter,stack);
    }
    @Override public boolean isInfinite(ItemStack stack,ItemStack bow,Player player){return false;}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        RunicEquipmentItem.tooltip(RunicAssembly.ARROW,stack,lines);
        if(RunicAssembly.ARROW.valid(stack)){var s=RunicRangedStats.arrow(stack);lines.add(Component.literal(String.format(java.util.Locale.ROOT,"Velocity: %.0f%% | Spread: %.0f%% | Damage: %.0f%%",s.speed()*100,s.spread()*100,s.damage()*100)));}
    }
}
