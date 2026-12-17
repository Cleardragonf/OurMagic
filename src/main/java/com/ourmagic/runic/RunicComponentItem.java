package com.ourmagic.runic;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public final class RunicComponentItem extends Item {
    public RunicComponentItem(Properties properties){super(properties);}
    @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,java.util.List<Component> tooltip,net.minecraft.world.item.TooltipFlag flag){
        var stats=RunicMaterialStats.from(stack);
        if(stats==null)return;
        tooltip.add(Component.literal("Durability: "+stats.durability()+" | Hardness: "+stats.hardness()+" | Sharpness: "+stats.sharpness()));
        tooltip.add(Component.literal("Protection: "+stats.protection()+" | Weight: "+stats.weight()+" | Stability: "+stats.stability()));
        tooltip.add(Component.literal("Conductivity: "+stats.conductivity()+" | Rune capacity: "+stats.capacity()+" | Efficiency: "+stats.efficiency()));
        tooltip.add(Component.literal("Affinity: "+stats.affinity()));
    }
    @Override public Component getName(ItemStack stack){
        var tag=stack.getTag();
        if(tag!=null){
            var part=RunicPart.read(tag.getString("Part"));
            for(var m:MoltenMetals.values())if(part!=null&&m.id.equals(tag.getString("Material")))
                return Component.translatable("material.ourmagic."+m.id).append(" ").append(Component.translatable("part.ourmagic."+part.id));
        }
        return super.getName(stack);
    }
}
