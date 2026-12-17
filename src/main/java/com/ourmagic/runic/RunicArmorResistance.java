package com.ourmagic.runic;
import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModItems;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RunicArmorResistance {
    private static String element(DamageSource s){
        if(s.is(DamageTypeTags.BYPASSES_INVULNERABILITY))return "";
        if(s.is(DamageTypeTags.IS_FIRE))return "fire";
        if(s.is(DamageTypes.FREEZE))return "frost";
        if(s.is(DamageTypes.LIGHTNING_BOLT))return "storm";
        if(s.is(DamageTypes.DROWN))return "water";
        if(s.is(DamageTypes.FALL)||s.is(DamageTypes.FLY_INTO_WALL))return "earth";
        if(s.is(DamageTypes.MAGIC)||s.is(DamageTypes.INDIRECT_MAGIC))return "arcane";
        if(s.is(DamageTypes.WITHER))return "dark";
        if(s.is(DamageTypes.MOB_ATTACK)||s.is(DamageTypes.PLAYER_ATTACK)||s.is(DamageTypeTags.IS_PROJECTILE))return "physical";
        return "";
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent event){
        String element=element(event.getSource());if(element.isEmpty()||event.getEntity().level().isClientSide)return;
        double resistance=0;
        for(var stack:event.getEntity().getArmorSlots())for(var kind:new RunicAssembly[]{RunicAssembly.HELMET,RunicAssembly.CHESTPLATE,RunicAssembly.LEGGINGS,RunicAssembly.BOOTS}){
            if(!stack.is(ModItems.RUNIC_EQUIPMENT.get(kind).get())||!kind.valid(stack))continue;
            for(var entry:kind.softParts(stack).entrySet()){
                var m=entry.getValue();if(m.element.equals(element))resistance+=m.resistance*(entry.getKey().equals("lining")?1:entry.getKey().equals("padding")?.25:.1);
            }
        }
        event.setAmount((float)(event.getAmount()*(1-Math.min(75,resistance)/100)));
    }
}
