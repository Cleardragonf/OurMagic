package com.ourmagic.network;

import com.ourmagic.client.ClientRitualMarkings;
import com.ourmagic.magic.ritual.RitualDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Dimension-local visual snapshot. Progress -1 denotes a finished inscription. */
public record RitualMarkingsPacket(String dimension,List<Entry> entries) {
    public record Entry(BlockPos center,RitualDesign design,int progress) {}
    public RitualMarkingsPacket { entries=List.copyOf(entries); }
    public static void encode(RitualMarkingsPacket packet,FriendlyByteBuf buf) {
        buf.writeUtf(packet.dimension,256); buf.writeVarInt(packet.entries.size());
        for(Entry e:packet.entries) {
            buf.writeBlockPos(e.center); buf.writeEnum(e.design); buf.writeVarInt(e.progress);
        }
    }
    public static RitualMarkingsPacket decode(FriendlyByteBuf buf) {
        String dimension=buf.readUtf(256);
        int count=buf.readVarInt();
        if(count<0 || count>128) throw new IllegalArgumentException("Invalid ritual count");
        List<Entry> entries=new ArrayList<>(count);
        for(int i=0;i<count;i++) {
            BlockPos center=buf.readBlockPos(); RitualDesign design=buf.readEnum(RitualDesign.class);
            int progress=buf.readVarInt();
            if(progress< -1 || progress>8192) throw new IllegalArgumentException("Invalid ritual progress");
            entries.add(new Entry(center,design,progress));
        }
        return new RitualMarkingsPacket(dimension,entries);
    }
    public static void handle(RitualMarkingsPacket packet,Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ClientRitualMarkings.accept(packet)));
        context.setPacketHandled(true);
    }
}
