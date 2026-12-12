package com.ourmagic.network;

import com.ourmagic.item.GrimoireItem;
import com.ourmagic.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Persists a spell-roll selection made in the Grimoire GUI to the actual held book. */
public record GrimoireSelectSpellPacket(InteractionHand hand, int spellIndex) {
    public static void encode(GrimoireSelectSpellPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.hand);
        buffer.writeVarInt(packet.spellIndex);
    }

    public static GrimoireSelectSpellPacket decode(FriendlyByteBuf buffer) {
        return new GrimoireSelectSpellPacket(buffer.readEnum(InteractionHand.class), buffer.readVarInt());
    }

    public static void handle(GrimoireSelectSpellPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            ItemStack book = player.getItemInHand(packet.hand);
            if (!book.is(ModItems.GRIMOIRE.get()) || !GrimoireItem.setSelectedIndex(book, packet.spellIndex)) {
                return;
            }
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.inventoryMenu.broadcastChanges();
            syncHandStack(player, packet.hand, book);
        });
        context.setPacketHandled(true);
    }

    private static void syncHandStack(ServerPlayer player, InteractionHand hand, ItemStack book) {
        if (hand == InteractionHand.OFF_HAND) {
            player.connection.send(new ClientboundContainerSetSlotPacket(
                    ClientboundContainerSetSlotPacket.PLAYER_INVENTORY,
                    0,
                    net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND,
                    book.copy()));
            return;
        }
        int slot = player.getInventory().selected;
        player.connection.send(new ClientboundContainerSetSlotPacket(
                ClientboundContainerSetSlotPacket.PLAYER_INVENTORY,
                0,
                slot,
                book.copy()));
    }
}
