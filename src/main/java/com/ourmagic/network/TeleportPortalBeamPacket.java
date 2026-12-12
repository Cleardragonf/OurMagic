package com.ourmagic.network;

import com.ourmagic.block.entity.TeleportPortalBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Synchronizes only the transient teleport beam animation.
 *
 * This packet deliberately avoids a vanilla block-state update. Camouflage may
 * represent a manually hidden portal as client-side AIR; restoring the real
 * BlockState during activation would make the portal flash through the cloak.
 */
public record TeleportPortalBeamPacket(BlockPos pos, long beamTick, int beamDirection) {
    public TeleportPortalBeamPacket {
        pos = pos.immutable();
    }

    public static void encode(TeleportPortalBeamPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeLong(packet.beamTick);
        buffer.writeByte(packet.beamDirection);
    }

    public static TeleportPortalBeamPacket decode(FriendlyByteBuf buffer) {
        return new TeleportPortalBeamPacket(buffer.readBlockPos(), buffer.readLong(), buffer.readByte());
    }

    public static void handle(TeleportPortalBeamPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> applyClient(packet)));
        context.setPacketHandled(true);
    }

    private static void applyClient(TeleportPortalBeamPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.hasChunkAt(packet.pos)) {
            return;
        }
        BlockEntity blockEntity = minecraft.level.getBlockEntity(packet.pos);
        if (blockEntity instanceof TeleportPortalBlockEntity portal) {
            portal.applyClientBeam(packet.beamTick, packet.beamDirection);
        }
    }
}
