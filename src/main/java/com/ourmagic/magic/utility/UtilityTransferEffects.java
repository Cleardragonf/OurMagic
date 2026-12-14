package com.ourmagic.magic.utility;

import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.network.UtilityTransferPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Dispatches bounded cosmetic snapshots after a successful relocation. */
public final class UtilityTransferEffects {
    private UtilityTransferEffects(){}
    private static final double VIEW_RANGE_SQR=96.0*96.0;
    public static void send(ServerLevel level,BlockPos anchor,boolean packing,List<UtilityTransferPacket.Cell> solids){
        if(solids.isEmpty())return;
        Vec3 center=Vec3.atCenterOf(anchor);
        String dimension=level.dimension().location().toString();
        for(ServerPlayer observer:level.players()){
            if(observer.distanceToSqr(center)>VIEW_RANGE_SQR||!level.hasChunkAt(anchor))continue;
            BlockPos viewer=observer.blockPosition();
            if(WorldWards.hideParticleEffectFrom(level,viewer,anchor))continue;
            List<UtilityTransferPacket.Cell> visible=new ArrayList<>();
            for(var cell:solids){
                if(WorldWards.hideParticleTransferFrom(level,viewer,cell.pos(),anchor)
                    ||WorldWards.hideParticleEffectFrom(level,viewer,cell.pos()))continue;
                visible.add(cell);
            }
            if(visible.isEmpty())continue;
            // Even sampling across the source cuboid, not every nth air cell.
            List<UtilityTransferPacket.Cell> sample=new ArrayList<>();
            int limit=Math.min(visible.size(),UtilityTransferPacket.MAX_CELLS);
            for(int i=0;i<limit;i++)sample.add(visible.get((int)((long)i*visible.size()/limit)));
            // A wave: pack the high/far blocks first, unpack from the ground upward.
            Comparator<UtilityTransferPacket.Cell> order=Comparator.comparingInt((UtilityTransferPacket.Cell c)->c.pos().getY())
                .thenComparingDouble(c->c.pos().distSqr(anchor))
                .thenComparingLong(c->c.pos().asLong());
            sample.sort(packing?order.reversed():order);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->observer),new UtilityTransferPacket(dimension,anchor,packing,sample));
        }
    }
}
