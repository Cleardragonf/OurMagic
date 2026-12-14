package com.ourmagic.network;

import com.ourmagic.client.ClientUtilityTransfers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Visual-only transfer. No inventories, NBT, or authority to mutate world state. */
public record UtilityTransferPacket(String dimension, BlockPos anchor, boolean packing, List<Cell> cells) {
    public static final int MAX_CELLS = 192;
    public UtilityTransferPacket {
        anchor = anchor.immutable();
        cells = List.copyOf(cells);
        if (cells.size() > MAX_CELLS) throw new IllegalArgumentException("Too many animated cells");
    }
    public record Cell(BlockPos pos, int stateId) {
        public Cell { pos = pos.immutable(); }
    }
    public static void encode(UtilityTransferPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.dimension,256);
        buffer.writeBlockPos(packet.anchor);
        buffer.writeBoolean(packet.packing);
        buffer.writeVarInt(packet.cells.size());
        for(Cell cell:packet.cells){
            buffer.writeBlockPos(cell.pos);
            buffer.writeVarInt(cell.stateId);
        }
    }
    public static UtilityTransferPacket decode(FriendlyByteBuf buffer) {
        String dimension=buffer.readUtf(256);
        BlockPos anchor=buffer.readBlockPos();
        boolean packing=buffer.readBoolean();
        int count=buffer.readVarInt();
        if(count<0||count>MAX_CELLS) throw new IllegalArgumentException("Invalid animated cell count");
        List<Cell> cells=new ArrayList<>(count);
        for(int i=0;i<count;i++){
            BlockPos pos=buffer.readBlockPos();
            int state=buffer.readVarInt();
            if(state<0||Math.abs((long)pos.getX()-anchor.getX())>96||Math.abs((long)pos.getY()-anchor.getY())>96||Math.abs((long)pos.getZ()-anchor.getZ())>96)
                throw new IllegalArgumentException("Invalid transfer cell");
            cells.add(new Cell(pos,state));
        }
        return new UtilityTransferPacket(dimension,anchor,packing,cells);
    }
    public static void handle(UtilityTransferPacket packet,Supplier<NetworkEvent.Context> supplier){
        NetworkEvent.Context context=supplier.get();
        context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ClientUtilityTransfers.accept(packet)));
        context.setPacketHandled(true);
    }
}
