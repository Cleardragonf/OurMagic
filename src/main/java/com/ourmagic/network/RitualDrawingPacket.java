package com.ourmagic.network;

import com.ourmagic.client.ClientRitualDrawing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.UUID;
import java.util.function.Supplier;

public record RitualDrawingPacket(UUID player, boolean active, net.minecraft.core.BlockPos center, int radius) {
    public static void encode(RitualDrawingPacket packet,FriendlyByteBuf buf) {
        buf.writeUUID(packet.player); buf.writeBoolean(packet.active); buf.writeBlockPos(packet.center); buf.writeVarInt(packet.radius);
    }
    public static RitualDrawingPacket decode(FriendlyByteBuf buf) {
        return new RitualDrawingPacket(buf.readUUID(),buf.readBoolean(),buf.readBlockPos(),buf.readVarInt());
    }
    public static void handle(RitualDrawingPacket packet,Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ClientRitualDrawing.accept(packet)));
        context.setPacketHandled(true);
    }
}
