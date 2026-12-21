package com.ourmagic.cooking;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "ourmagic", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PreparationTooltip {
    private PreparationTooltip() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var technique = PreparationIngredients.technique(stack);
        if (technique == null || !stack.hasTag()) return;
        if (PreparationQuality.prepared(stack)) {
            event.getToolTip().add(Component.literal("Prepared: " + technique.label())
                .withStyle(ChatFormatting.GREEN));
        } else if (stack.getTag().getInt("OurMagicPreparationProgress") > 0) {
            int progress = stack.getTag().getInt("OurMagicPreparationProgress");
            int required = event.getEntity() == null ? technique.requiredActions()
                : PreparationMastery.requiredActions(event.getEntity(), technique);
            event.getToolTip().add(Component.literal(technique.label() + " progress: "
                + Math.min(progress, required) + "/" + required).withStyle(ChatFormatting.GRAY));
        }
    }
}
