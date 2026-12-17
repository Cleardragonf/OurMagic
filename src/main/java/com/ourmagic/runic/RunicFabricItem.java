package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import java.util.List;
public final class RunicFabricItem extends Item {
    public RunicFabricItem(Properties p){super(p);}
    @Override public Component getName(ItemStack s){var m=RunicSoftMaterial.read(s);return m==null?super.getName(s):Component.translatable("soft.ourmagic."+m.id);}
    @Override public void appendHoverText(ItemStack s,Level l,List<Component> lines,TooltipFlag flag){var m=RunicSoftMaterial.read(s);if(m!=null)lines.add(Component.literal(m.element+" resistance: "+m.resistance+"% | Weight: "+m.weight));}
}
