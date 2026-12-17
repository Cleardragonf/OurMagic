package com.ourmagic.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;

public class GuideBookItem extends Item {
    private final int volume;

    public GuideBookItem(Properties properties) { this(properties, 0); }
    public GuideBookItem(Properties properties, int volume) {
        super(properties);
        this.volume = volume;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientAccess.openGuide(volume));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @OnlyIn(Dist.CLIENT)
    private static final class ClientAccess {
        private ClientAccess() {
        }

        private static void openGuide(int volume) {
            com.ourmagic.client.GuideBookScreen.open(volume);
        }
    }
}
