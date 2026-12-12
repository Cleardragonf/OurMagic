package com.ourmagic.network;

import com.ourmagic.client.WardCoreScreen;
import com.ourmagic.magic.ward.WorldWards;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Supplier;

public record WardCoreDataPacket(BlockPos anchor, String shape, int radius, int maxRadius, boolean valid,
                                 int spaces, int perimeterCount, int stoneCount, int slots,
                                 List<EnergyEntry> energy, List<ModuleEntry> modules) {
    public static void send(ServerPlayer player, ServerLevel level, BlockPos pos) {
        WorldWards.coreSnapshot(level, pos).ifPresent(snapshot -> {
            List<EnergyEntry> energy = snapshot.energy().stream()
                    .map(entry -> new EnergyEntry(entry.name(), entry.stored(), entry.capacity()))
                    .toList();
            List<ModuleEntry> modules = snapshot.modules().stream()
                    .map(module -> new ModuleEntry(module.index(), module.name(), module.spellKey(), module.category(), module.enabled(), module.passiveCost(), module.activeCost(), module.level(), module.maxLevel()))
                    .toList();
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WardCoreDataPacket(snapshot.anchor(), snapshot.shape().name(),
                    snapshot.radius(), snapshot.maxRadius(), snapshot.valid(), snapshot.spaces(), snapshot.perimeterCount(), snapshot.stoneCount(), snapshot.slots(), energy, modules));
        });
    }

    public static void encode(WardCoreDataPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.anchor);
        buffer.writeUtf(packet.shape, 16);
        buffer.writeVarInt(packet.radius);
        buffer.writeVarInt(packet.maxRadius);
        buffer.writeBoolean(packet.valid);
        buffer.writeVarInt(packet.spaces);
        buffer.writeVarInt(packet.perimeterCount);
        buffer.writeVarInt(packet.stoneCount);
        buffer.writeVarInt(packet.slots);
        buffer.writeCollection(packet.energy, (buf, entry) -> {
            buf.writeUtf(entry.name, 24);
            buf.writeVarInt(entry.stored);
            buf.writeVarInt(entry.capacity);
        });
        buffer.writeCollection(packet.modules, (buf, module) -> {
            buf.writeVarInt(module.index);
            buf.writeUtf(module.name, 96);
            buf.writeUtf(module.spellKey, 96);
            buf.writeUtf(module.category, 24);
            buf.writeBoolean(module.enabled);
            buf.writeUtf(module.passiveCost, 128);
            buf.writeUtf(module.activeCost, 128);
            buf.writeVarInt(module.level);
            buf.writeVarInt(module.maxLevel);
        });
    }

    public static WardCoreDataPacket decode(FriendlyByteBuf buffer) {
        BlockPos anchor = buffer.readBlockPos();
        String shape = buffer.readUtf(16);
        int radius = buffer.readVarInt();
        int maxRadius = buffer.readVarInt();
        boolean valid = buffer.readBoolean();
        int spaces = buffer.readVarInt();
        int perimeterCount = buffer.readVarInt();
        int stoneCount = buffer.readVarInt();
        int slots = buffer.readVarInt();
        List<EnergyEntry> energy = buffer.readList(buf -> new EnergyEntry(buf.readUtf(24), buf.readVarInt(), buf.readVarInt()));
        List<ModuleEntry> modules = buffer.readList(buf -> new ModuleEntry(buf.readVarInt(), buf.readUtf(96), buf.readUtf(96), buf.readUtf(24), buf.readBoolean(), buf.readUtf(128), buf.readUtf(128), buf.readVarInt(), buf.readVarInt()));
        return new WardCoreDataPacket(anchor, shape, radius, maxRadius, valid, spaces, perimeterCount, stoneCount, slots, energy, modules);
    }

    public static void handle(WardCoreDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WardCoreScreen.accept(packet)));
        context.setPacketHandled(true);
    }

    public record EnergyEntry(String name, int stored, int capacity) {
    }

    public record ModuleEntry(int index, String name, String spellKey, String category, boolean enabled, String passiveCost, String activeCost, int level, int maxLevel) {
    }
}
