package com.ourmagic.cooking;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class PreparationMastery {
    private static final String KEY = "OurMagicPreparationMastery";
    private PreparationMastery() {}

    public static int completions(Player player, PreparationTechnique technique) {
        return Math.max(0, player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
            .getCompound(KEY).getInt(technique.name()));
    }

    public static int requiredActions(Player player, PreparationTechnique technique) {
        int count = completions(player, technique);
        int reduction = count >= 150 ? 2 : count >= 30 ? 1 : 0;
        return Math.max(1, technique.requiredActions() - reduction);
    }

    public static void complete(Player player, PreparationTechnique technique) {
        if (player.level().isClientSide) return;
        CompoundTag persistent = player.getPersistentData();
        CompoundTag root = persistent.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag mastery = root.getCompound(KEY);
        int count = completions(player, technique);
        mastery.putInt(technique.name(), count == Integer.MAX_VALUE ? count : count + 1);
        root.put(KEY, mastery);
        persistent.put(Player.PERSISTED_NBT_TAG, root);
    }
}
