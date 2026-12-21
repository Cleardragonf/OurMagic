package com.ourmagic.cooking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Locale;

@Mod.EventBusSubscriber(modid="ourmagic")
public final class CulinaryQualityTooltip {
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event){
        var stack=event.getItemStack();
        if(!stack.hasTag())return;
        if(stack.getTag().contains("OurMagicCarvedFrom")){
            var id=net.minecraft.resources.ResourceLocation.tryParse(stack.getTag().getString("OurMagicCarvedFrom"));
            if(id!=null&&net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(id)){
                var source=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(id);
                if(source!=null)event.getToolTip().add(Component.literal("Carved from: ").append(new net.minecraft.world.item.ItemStack(source).getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
        if(!stack.getTag().contains(CulinaryMastery.QUALITY_KEY))return;
        var quality=CulinaryMastery.quality(stack);
        ChatFormatting color=switch(quality){
            case RUINED -> ChatFormatting.GRAY;
            case NORMAL -> ChatFormatting.WHITE;
            case FINE -> ChatFormatting.GREEN;
            case EXCELLENT -> ChatFormatting.AQUA;
            case MASTERWORK -> ChatFormatting.GOLD;
        };
        event.getToolTip().add(Component.translatable("quality.ourmagic.culinary."+quality.name().toLowerCase(Locale.ROOT)).withStyle(color));
        if(stack.getTag().hasUUID("OurMagicSignatureChef"))event.getToolTip().add(Component.literal("Signature dish • "+(stack.getTag().contains("OurMagicSignatureName")?stack.getTag().getString("OurMagicSignatureName"):stack.getTag().getUUID("OurMagicSignatureChef").toString())).withStyle(ChatFormatting.GOLD));
        var food=stack.getItem().getFoodProperties(stack,event.getEntity());
        if(food!=null)event.getToolTip().add(Component.translatable("tooltip.ourmagic.culinary.nutrition",food.getNutrition(),String.format(Locale.ROOT,"%.1f",food.getNutrition()*food.getSaturationModifier()*2)).withStyle(ChatFormatting.GRAY));
    }
}
