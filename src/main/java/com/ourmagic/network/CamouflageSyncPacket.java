package com.ourmagic.network;

import com.ourmagic.client.ClientCamouflageState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> client Camouflage Ward state.
 *
 * The territory descriptor is used as an invisible depth-only barrier for
 * entities/translucent effects. Block positions explicitly selected by the
 * owner are sent with their authoritative server state and are locally hidden
 * on outside clients only. No server world blocks are replaced.
 */
public record CamouflageSyncPacket(String dimension, List<Zone> zones) {
    public CamouflageSyncPacket {
        zones = List.copyOf(zones);
    }

    public static void encode(CamouflageSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.dimension, 256);
        buffer.writeVarInt(packet.zones.size());
        for (Zone zone : packet.zones) {
            buffer.writeBlockPos(zone.anchor);
            buffer.writeUtf(zone.shape, 16);
            buffer.writeVarInt(zone.radius);
            buffer.writeDouble(zone.minX);
            buffer.writeDouble(zone.minY);
            buffer.writeDouble(zone.minZ);
            buffer.writeDouble(zone.maxX);
            buffer.writeDouble(zone.maxY);
            buffer.writeDouble(zone.maxZ);

            buffer.writeVarInt(zone.points.size());
            for (BlockPos point : zone.points) {
                buffer.writeBlockPos(point);
            }

            buffer.writeVarInt(zone.hiddenBlocks.size());
            for (HiddenBlock hidden : zone.hiddenBlocks) {
                buffer.writeBlockPos(hidden.pos);
                buffer.writeVarInt(hidden.stateId);
                buffer.writeBoolean(hidden.blockEntityTag != null);
                if (hidden.blockEntityTag != null) {
                    buffer.writeNbt(hidden.blockEntityTag);
                }
            }
        }
    }

    public static CamouflageSyncPacket decode(FriendlyByteBuf buffer) {
        String dimension = buffer.readUtf(256);
        int count = buffer.readVarInt();
        List<Zone> zones = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            BlockPos anchor = buffer.readBlockPos();
            String shape = buffer.readUtf(16);
            int radius = buffer.readVarInt();
            double minX = buffer.readDouble();
            double minY = buffer.readDouble();
            double minZ = buffer.readDouble();
            double maxX = buffer.readDouble();
            double maxY = buffer.readDouble();
            double maxZ = buffer.readDouble();

            int pointCount = buffer.readVarInt();
            List<BlockPos> points = new ArrayList<>(Math.max(0, pointCount));
            for (int p = 0; p < pointCount; p++) {
                points.add(buffer.readBlockPos());
            }

            int hiddenCount = buffer.readVarInt();
            List<HiddenBlock> hiddenBlocks = new ArrayList<>(Math.max(0, hiddenCount));
            for (int h = 0; h < hiddenCount; h++) {
                BlockPos pos = buffer.readBlockPos();
                int stateId = buffer.readVarInt();
                CompoundTag blockEntityTag = buffer.readBoolean() ? buffer.readNbt() : null;
                hiddenBlocks.add(new HiddenBlock(pos, stateId, blockEntityTag));
            }

            zones.add(new Zone(anchor, shape, radius, minX, minY, minZ, maxX, maxY, maxZ, points, hiddenBlocks));
        }
        return new CamouflageSyncPacket(dimension, zones);
    }

    public static void handle(CamouflageSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientCamouflageState.accept(packet.dimension, packet.zones)));
        context.setPacketHandled(true);
    }

    public record Zone(BlockPos anchor, String shape, int radius,
                       double minX, double minY, double minZ,
                       double maxX, double maxY, double maxZ,
                       List<BlockPos> points,
                       List<HiddenBlock> hiddenBlocks) {
        public Zone {
            anchor = anchor.immutable();
            shape = shape == null ? "CUBE" : shape;
            radius = Math.max(1, radius);
            points = List.copyOf(points);
            hiddenBlocks = List.copyOf(hiddenBlocks);
        }
    }

    public record HiddenBlock(BlockPos pos, int stateId, CompoundTag blockEntityTag) {
        public HiddenBlock {
            pos = pos.immutable();
            blockEntityTag = blockEntityTag == null ? null : blockEntityTag.copy();
        }
    }
}
