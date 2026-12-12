package com.ourmagic.network;

import com.ourmagic.magic.ward.WorldWards;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record WardCoreControlPacket(BlockPos anchor, Action action, int moduleIndex) {
    public static void encode(WardCoreControlPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.anchor);
        buffer.writeEnum(packet.action);
        buffer.writeVarInt(packet.moduleIndex + 1);
    }

    public static WardCoreControlPacket decode(FriendlyByteBuf buffer) {
        return new WardCoreControlPacket(buffer.readBlockPos(), buffer.readEnum(Action.class), buffer.readVarInt() - 1);
    }

    public static void handle(WardCoreControlPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.level() instanceof ServerLevel level)) {
                return;
            }
            if (player.distanceToSqr(packet.anchor.getX() + 0.5D, packet.anchor.getY() + 0.5D, packet.anchor.getZ() + 0.5D) > 144.0D) {
                player.displayClientMessage(Component.literal("You are too far from that Ward Core.").withStyle(ChatFormatting.RED), false);
                return;
            }

            WorldWards.ApplyResult result = switch (packet.action) {
                case REFRESH -> new WorldWards.ApplyResult(true, "Ward Core refreshed.");
                case CYCLE_SHAPE -> WorldWards.cycleTerritoryShape(level, packet.anchor, player);
                case RADIUS_DOWN -> WorldWards.changeTerritoryRadius(level, packet.anchor, player, -1);
                case RADIUS_UP -> WorldWards.changeTerritoryRadius(level, packet.anchor, player, 1);
                case TOGGLE_MODULE -> WorldWards.toggleModule(level, packet.anchor, player, packet.moduleIndex);
                case LEVEL_DOWN -> WorldWards.changeModuleLevel(level, packet.anchor, player, packet.moduleIndex, -1);
                case LEVEL_DOWN_10 -> WorldWards.changeModuleLevel(level, packet.anchor, player, packet.moduleIndex, -10);
                case LEVEL_UP -> WorldWards.changeModuleLevel(level, packet.anchor, player, packet.moduleIndex, 1);
                case LEVEL_UP_10 -> WorldWards.changeModuleLevel(level, packet.anchor, player, packet.moduleIndex, 10);
                case REMOVE_MODULE -> WorldWards.removeModule(level, packet.anchor, player, packet.moduleIndex);
                case OUTLINE -> new WorldWards.ApplyResult(WorldWards.showOutline(level, packet.anchor), "Showing Ward Core territory boundary.");
            };
            if (!result.message().isBlank()) {
                player.displayClientMessage(Component.literal(result.message()).withStyle(result.success() ? ChatFormatting.AQUA : ChatFormatting.RED), false);
            }
            WardCoreDataPacket.send(player, level, packet.anchor);
        });
        context.setPacketHandled(true);
    }

    public enum Action {
        REFRESH,
        CYCLE_SHAPE,
        RADIUS_DOWN,
        RADIUS_UP,
        TOGGLE_MODULE,
        LEVEL_DOWN,
        LEVEL_DOWN_10,
        LEVEL_UP,
        LEVEL_UP_10,
        REMOVE_MODULE,
        OUTLINE
    }
}
