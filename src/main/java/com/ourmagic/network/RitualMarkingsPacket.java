package com.ourmagic.network;

import com.ourmagic.client.ClientRitualMarkings;
import com.ourmagic.magic.ritual.RitualDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Dimension-local visual snapshot. Progress -1 is dormant, -2 creating, -3 complete, -4 an open gateway. */
public record RitualMarkingsPacket(String dimension,List<Entry> entries) {
    public record Offering(int itemId,int count) {}
    public record Entry(BlockPos center,RitualDesign design,int progress,List<Offering> offerings,int gatewayStage,int manaSurcharge) {
        public Entry { offerings=List.copyOf(offerings); }
        public Entry(BlockPos center,RitualDesign design,int progress,List<Offering> offerings){this(center,design,progress,offerings,-1,-1);}
    }
    public RitualMarkingsPacket { entries=List.copyOf(entries); }
    public static void encode(RitualMarkingsPacket packet,FriendlyByteBuf buf) {
        buf.writeUtf(packet.dimension,256); buf.writeVarInt(packet.entries.size());
        for(Entry e:packet.entries) {
            buf.writeBlockPos(e.center); buf.writeEnum(e.design); buf.writeVarInt(e.progress);
            buf.writeVarInt(e.gatewayStage); buf.writeVarInt(e.manaSurcharge); buf.writeVarInt(e.offerings.size());
            for(Offering slot:e.offerings) {buf.writeVarInt(slot.itemId());buf.writeVarInt(slot.count());}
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
            int gatewayStage=buf.readVarInt();
            if(gatewayStage< -1||gatewayStage>80)throw new IllegalArgumentException("Invalid gateway stage");
            int manaSurcharge=buf.readVarInt();
            if(manaSurcharge< -1)throw new IllegalArgumentException("Invalid ritual surcharge");
            int slots=buf.readVarInt();
            if(slots<0 || slots>8 || (progress<0?slots!=design.slots:slots!=0)) throw new IllegalArgumentException("Invalid offering count");
            List<Offering> offerings=new ArrayList<>(slots);
            for(int j=0;j<slots;j++) {
                int id=buf.readVarInt();
                int quantity=buf.readVarInt();
                if(quantity<0||quantity>16384)throw new IllegalArgumentException("Invalid offering quantity");
                offerings.add(new Offering(id,quantity));
            }
            entries.add(new Entry(center,design,progress,offerings,gatewayStage,manaSurcharge));
        }
        return new RitualMarkingsPacket(dimension,entries);
    }
    public static void handle(RitualMarkingsPacket packet,Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ClientRitualMarkings.accept(packet)));
        context.setPacketHandled(true);
    }
}
