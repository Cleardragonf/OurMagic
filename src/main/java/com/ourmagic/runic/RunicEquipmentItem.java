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
        int max=stack.getMaxDamage();
        int damage=stack.getDamageValue();
        lines.add(Component.literal("Durability: "+Math.max(0,max-damage)+"/"+max+" | Rune capacity: "+s.capacity()));
        if(RunicInscriptions.hasInscriptions(stack)){
            boolean awakened=RunicInscriptions.awakened(stack);
            lines.add(Component.literal((awakened?"Empowered":"Dormant inscriptions")+" | "+RunicInscriptions.used(stack)+"/"+s.capacity()+" capacity used")
                .withStyle(awakened?net.minecraft.ChatFormatting.LIGHT_PURPLE:net.minecraft.ChatFormatting.GRAY));
            for(var rune:RunicInscriptions.runes(stack))
                lines.add(Component.literal("  "+rune.id+" ("+rune.element.displayName()+")").withStyle(net.minecraft.ChatFormatting.AQUA));
            int written=RunicInscriptions.expressions(stack).size()+RunicInscriptions.recipes(stack).size();
            if(written>0)lines.add(Component.literal("  "+written+" written inscription(s)").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
            for(var type:com.ourmagic.magic.energy.MagicEnergyType.values()){
                int chargeMax=RunicInscriptions.maxCharge(stack,type);
                if(chargeMax>0)lines.add(Component.literal("  "+type.displayName()+" charge: "+RunicInscriptions.charge(stack,type)+"/"+chargeMax).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
        boolean shift=net.minecraftforge.fml.loading.FMLEnvironment.dist==net.minecraftforge.api.distmarker.Dist.CLIENT
            && net.minecraftforge.fml.DistExecutor.unsafeCallWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->ClientKeys::shift)==Boolean.TRUE;
        if(!shift){lines.add(Component.literal("Hold Shift for repair materials").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));return;}
        if(max<=0){lines.add(Component.literal("No durability repairs required"));return;}
        if(damage<=0){lines.add(Component.literal("No repairs needed").withStyle(net.minecraft.ChatFormatting.GRAY));return;}
        var recovery=RunicRecovery.of(stack);
        if(recovery==null)return;
        lines.add(Component.literal("Repair materials").withStyle(net.minecraft.ChatFormatting.GOLD));
        recovery.repairMetals(damage,max).entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e->
            lines.add(Component.literal("  "+e.getValue()+" mB ").append(Component.translatable("material.ourmagic."+e.getKey().id)).withStyle(net.minecraft.ChatFormatting.GRAY)));
        for(var material:recovery.repairFabrics(damage,max))
            lines.add(Component.literal("  "+material.getCount()+" x ").append(material.getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private static final class ClientKeys {
        static Boolean shift(){return net.minecraft.client.gui.screens.Screen.hasShiftDown();}
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){tooltip(kind,stack,lines);}
}
