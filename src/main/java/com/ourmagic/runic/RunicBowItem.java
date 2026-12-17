package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class RunicBowItem extends BowItem {
    public RunicBowItem(Properties properties){super(properties);}
    @Override public int getMaxDamage(ItemStack stack){return RunicEquipmentStats.of(RunicAssembly.BOW,stack).durability();}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        RunicEquipmentItem.tooltip(RunicAssembly.BOW,stack,lines);
    }
    @Override public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        if(!RunicAssembly.BOW.valid(player.getItemInHand(hand)))return net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand));
        return super.use(level,player,hand);
    }
}
