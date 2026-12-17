package com.ourmagic.runic;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public final class RunicComponentItem extends Item {
    public RunicComponentItem(Properties properties){super(properties);}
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
