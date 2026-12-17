package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import java.util.List;
public class RunicEquipmentItem extends Item {
    private final RunicAssembly kind;
    public RunicEquipmentItem(RunicAssembly kind,Properties p){super(p);this.kind=kind;}
    public static void tooltip(RunicAssembly kind,ItemStack stack,List<Component> lines){
        var s=RunicEquipmentStats.of(kind,stack);
        if(!kind.valid(stack)){lines.add(Component.literal("Unassembled"));return;}
        lines.add(Component.literal("Durability: "+s.durability()+" | Rune capacity: "+s.capacity()));
        kind.softParts(stack).forEach((slot,m)->lines.add(Component.literal(slot+": ").append(Component.translatable("soft.ourmagic."+m.id)).append(" ("+m.element+" +"+m.resistance+"%)")));
        for(var p:kind.pieces(stack))lines.add(Component.literal(p.slot()+": ").append(Component.translatable("material.ourmagic."+p.metal().id)));
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){tooltip(kind,stack,lines);}
}
