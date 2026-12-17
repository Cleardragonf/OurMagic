package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class RunicShieldItem extends ShieldItem {
    public RunicShieldItem(Properties p){super(p.durability(1));}
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack,net.minecraft.world.item.enchantment.Enchantment enchantment){
        return enchantment!=net.minecraft.world.item.enchantment.Enchantments.MENDING&&super.canApplyAtEnchantingTable(stack,enchantment);
    }
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack ingredient){return false;}
    @Override public boolean isRepairable(ItemStack stack){return false;}
    @Override public int getMaxDamage(ItemStack stack){return RunicEquipmentStats.of(RunicAssembly.SHIELD,stack).durability();}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){RunicEquipmentItem.tooltip(RunicAssembly.SHIELD,stack,lines);}
}
