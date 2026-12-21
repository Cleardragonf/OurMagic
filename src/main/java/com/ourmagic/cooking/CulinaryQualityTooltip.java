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
        if(!stack.hasTag()||!stack.getTag().contains(CulinaryMastery.QUALITY_KEY))return;
        var quality=CulinaryMastery.quality(stack);
        ChatFormatting color=switch(quality){
            case RUINED -> ChatFormatting.GRAY;
            case NORMAL -> ChatFormatting.WHITE;
            case FINE -> ChatFormatting.GREEN;
            case EXCELLENT -> ChatFormatting.AQUA;
            case MASTERWORK -> ChatFormatting.GOLD;
        };
        event.getToolTip().add(Component.translatable("quality.ourmagic.culinary."+quality.name().toLowerCase(Locale.ROOT)).withStyle(color));
    }
}
