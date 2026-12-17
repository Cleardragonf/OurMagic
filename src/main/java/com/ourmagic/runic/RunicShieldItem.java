package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class RunicShieldItem extends ShieldItem {
    public RunicShieldItem(Properties p){super(p.durability(1));}
    @Override public int getMaxDamage(ItemStack stack){return RunicEquipmentStats.of(RunicAssembly.SHIELD,stack).durability();}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){RunicEquipmentItem.tooltip(RunicAssembly.SHIELD,stack,lines);}
}
