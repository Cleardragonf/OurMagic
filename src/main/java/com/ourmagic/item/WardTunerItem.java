package com.ourmagic.item;

import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class WardTunerItem extends Item {
    public static final String TAG_WARD_STONE = "OurMagicWardStone";
    public static final String TAG_DIMENSION = "OurMagicWardDimension";
    public static final String TAG_MODE = "OurMagicWardTunerMode";

    private enum TunerMode {
        PERIMETER,
        CAMOUFLAGE;

        private TunerMode next() {
            return this == PERIMETER ? CAMOUFLAGE : PERIMETER;
        }
    }

    public WardTunerItem(Properties properties) {
        super(properties);
    }

    /**
     * Right-clicking in the air switches between the original perimeter-linking
     * workflow and the new explicit Camouflage block-selection workflow.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        TunerMode next = mode(stack).next();
        stack.getOrCreateTag().putString(TAG_MODE, next.name());
        if (next == TunerMode.CAMOUFLAGE) {
            player.displayClientMessage(Component.literal("Ward Tuner: CAMOUFLAGE SELECT mode. Right-click blocks inside the bound Ward Core to hide/reveal them for outside viewers. Connected multiblocks toggle as one machine.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        } else {
            player.displayClientMessage(Component.literal("Ward Tuner: PERIMETER mode. Click a Ward Core, then Ward Perimeter Stones for Custom territory mode.")
                    .withStyle(ChatFormatting.AQUA), false);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.PASS;
        }

        ItemStack tuner = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();

        if (mode(tuner) == TunerMode.CAMOUFLAGE) {
            return useCamouflageMode(context, serverLevel, player, clicked);
        }

        // Original perimeter workflow.
        if (level.getBlockState(clicked).is(ModBlocks.WARD_STONE.get())) {
            rememberWardStone(context, serverLevel, clicked);
            player.displayClientMessage(Component.literal("Ward Tuner bound to Ward Core at " + clicked.toShortString()).withStyle(ChatFormatting.AQUA), false);
            WorldWards.showOutline(serverLevel, clicked);
            return InteractionResult.CONSUME;
        }

        boolean linkedPerimeter = WorldWards.isLinkedPerimeter(serverLevel, clicked);
        if (!level.getBlockState(clicked).is(ModBlocks.WARD_PERIMETER_STONE.get()) && !linkedPerimeter) {
            player.displayClientMessage(Component.literal("PERIMETER mode: click a Ward Core, then optional Ward Perimeter Stones. Right-click air to switch to Camouflage Select mode.")
                    .withStyle(ChatFormatting.YELLOW), false);
            return InteractionResult.CONSUME;
        }

        if (player.isShiftKeyDown()) {
            if (WorldWards.unlinkPerimeter(serverLevel, clicked)) {
                player.displayClientMessage(Component.literal("Unlinked Ward Perimeter Stone at " + clicked.toShortString()).withStyle(ChatFormatting.YELLOW), false);
            } else {
                player.displayClientMessage(Component.literal("That Ward Perimeter Stone was not linked.").withStyle(ChatFormatting.GRAY), false);
            }
            return InteractionResult.CONSUME;
        }

        CompoundTag tag = tuner.getOrCreateTag();
        if (!tag.contains(TAG_WARD_STONE) || !tag.contains(TAG_DIMENSION)) {
            player.displayClientMessage(Component.literal("Click a Ward Core first.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.CONSUME;
        }
        ResourceLocation storedDimension = ResourceLocation.tryParse(tag.getString(TAG_DIMENSION));
        if (!serverLevel.dimension().location().equals(storedDimension)) {
            player.displayClientMessage(Component.literal("That Ward Core is in another dimension.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.CONSUME;
        }

        BlockPos wardStone = BlockPos.of(tag.getLong(TAG_WARD_STONE));
        WorldWards.ApplyResult result = WorldWards.linkPerimeter(serverLevel, wardStone, clicked);
        if (result.success()) {
            player.displayClientMessage(Component.literal(result.message()).withStyle(ChatFormatting.AQUA), false);
            WorldWards.showOutline(serverLevel, wardStone);
        } else {
            player.displayClientMessage(Component.literal(result.message()).withStyle(ChatFormatting.RED), false);
        }
        return InteractionResult.CONSUME;
    }

    private static InteractionResult useCamouflageMode(UseOnContext context, ServerLevel level, ServerPlayer player, BlockPos clicked) {
        ItemStack tuner = context.getItemInHand();
        CompoundTag tag = tuner.getOrCreateTag();

        // First use in this mode can still bind a core if the tuner has no core.
        if (!tag.contains(TAG_WARD_STONE) || !tag.contains(TAG_DIMENSION)) {
            if (level.getBlockState(clicked).is(ModBlocks.WARD_STONE.get())) {
                rememberWardStone(context, level, clicked);
                player.displayClientMessage(Component.literal("Ward Tuner bound to Ward Core at " + clicked.toShortString()
                        + ". Click it again (or any block inside its territory) to toggle camouflage visibility.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.literal("CAMOUFLAGE SELECT mode: bind a Ward Core first.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.CONSUME;
        }

        ResourceLocation storedDimension = ResourceLocation.tryParse(tag.getString(TAG_DIMENSION));
        if (!level.dimension().location().equals(storedDimension)) {
            player.displayClientMessage(Component.literal("That Ward Core is in another dimension.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.CONSUME;
        }

        BlockPos wardStone = BlockPos.of(tag.getLong(TAG_WARD_STONE));
        WorldWards.ApplyResult result = WorldWards.toggleCamouflageHiddenBlock(level, wardStone, player, clicked);
        player.displayClientMessage(Component.literal(result.message())
                .withStyle(result.success() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED), false);
        return InteractionResult.CONSUME;
    }

    private static TunerMode mode(ItemStack stack) {
        String raw = stack.getOrCreateTag().getString(TAG_MODE);
        try {
            return TunerMode.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return TunerMode.PERIMETER;
        }
    }

    private static void rememberWardStone(UseOnContext context, ServerLevel level, BlockPos pos) {
        CompoundTag tag = context.getItemInHand().getOrCreateTag();
        tag.putLong(TAG_WARD_STONE, pos.asLong());
        tag.putString(TAG_DIMENSION, level.dimension().location().toString());
    }

    public static boolean hasBoundWardStone(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        return tag.contains(TAG_WARD_STONE) && tag.contains(TAG_DIMENSION);
    }

    public static boolean isBoundToDimension(ItemStack stack, ServerLevel level) {
        ResourceLocation storedDimension = ResourceLocation.tryParse(stack.getOrCreateTag().getString(TAG_DIMENSION));
        return level.dimension().location().equals(storedDimension);
    }

    public static BlockPos boundWardStone(ItemStack stack) {
        return BlockPos.of(stack.getOrCreateTag().getLong(TAG_WARD_STONE));
    }
}
