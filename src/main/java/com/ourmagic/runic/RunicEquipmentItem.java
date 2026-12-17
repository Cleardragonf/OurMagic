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
        if(RunicInscriptions.hasInscriptions(stack)){
            lines.add(Component.literal((RunicInscriptions.awakened(stack)?"Empowered":"Dormant inscriptions")+" | "+RunicInscriptions.used(stack)+"/"+s.capacity()+" rune capacity"));
            for(var rune:RunicInscriptions.runes(stack))lines.add(Component.literal("Rune: "+rune.id+" ("+rune.element.displayName()+")"));
            int inscriptions=RunicInscriptions.expressions(stack).size()+RunicInscriptions.recipes(stack).size();
            if(inscriptions>0)lines.add(Component.literal(inscriptions+" written inscription(s) | Inspect with an Asuran Inspection Shard"));
            for(var type:com.ourmagic.magic.energy.MagicEnergyType.values()){
                int max=RunicInscriptions.maxCharge(stack,type);
                if(max>0)lines.add(Component.literal(type.displayName()+" charge: "+RunicInscriptions.charge(stack,type)+"/"+max));
            }
        }
        kind.softParts(stack).forEach((slot,m)->lines.add(Component.literal(slot+": ").append(Component.translatable("soft.ourmagic."+m.id)).append(" ("+m.element+" +"+m.resistance+"%)")));
        for(var p:kind.pieces(stack))lines.add(Component.literal(p.slot()+": ").append(Component.translatable("material.ourmagic."+p.metal().id)));
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){tooltip(kind,stack,lines);}
}
