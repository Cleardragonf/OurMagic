package com.ourmagic.magic.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import com.ourmagic.magic.ward.WorldWards;

/** Creates a dry, lit landing deck in open space without clearing existing terrain or builds. */
public final class RealmLanding extends SavedData {
    private BlockPos anchor;
    private static RealmLanding load(CompoundTag tag){
        var data=new RealmLanding();
        if(tag.contains("Anchor"))data.anchor=BlockPos.of(tag.getLong("Anchor"));
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag){
        if(anchor!=null)tag.putLong("Anchor",anchor.asLong());
        return tag;
    }
    private static RealmLanding get(ServerLevel level){
        return level.getDataStorage().computeIfAbsent(RealmLanding::load,RealmLanding::new,"ourmagic_realm_landing");
    }
    public static void loadArea(ServerLevel level,BlockPos pos){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            level.getChunk((pos.getX()>>4)+x,(pos.getZ()>>4)+z);
    }
    public static boolean safe(ServerLevel level,ServerPlayer player,BlockPos pos){
        if(!level.isInWorldBounds(pos.below())||!level.isInWorldBounds(pos.above(2))
            ||!level.getWorldBorder().isWithinBounds(pos)||!level.hasChunkAt(pos)
            ||!level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)
            ||!level.getFluidState(pos.below()).isEmpty()
            ||!level.mayInteract(player,pos.below())||WorldWards.isMagicSuppressedAt(level,pos))return false;
        var floor=level.getBlockState(pos.below());
        if(floor.is(Blocks.MAGMA_BLOCK)||floor.is(Blocks.CAMPFIRE)||floor.is(Blocks.SOUL_CAMPFIRE)
            ||floor.is(Blocks.CACTUS)||floor.is(Blocks.POWDER_SNOW))return false;
        for(int y=0;y<=2;y++)if(!level.getBlockState(pos.above(y)).isAir()||!level.getFluidState(pos.above(y)).isEmpty())return false;
        // Use a null entity: the source player belongs to another level and must not affect collision checks.
        return level.noCollision(null,new AABB(pos.getX()+.15,pos.getY(),pos.getZ()+.15,pos.getX()+.85,pos.getY()+1.9,pos.getZ()+.85));
    }
    private static boolean freeDeck(ServerLevel level,ServerPlayer player,BlockPos center){
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=-1;y<=3;y++){
            BlockPos p=center.offset(x,y,z);
            if(!level.isInWorldBounds(p)||!level.getWorldBorder().isWithinBounds(p)
                ||!level.mayInteract(player,p)||WorldWards.isMagicSuppressedAt(level,p)
                ||!level.getBlockState(p).isAir()||!level.getFluidState(p).isEmpty())return false;
        }
        return level.getEntities((net.minecraft.world.entity.Entity)null,new AABB(center.offset(-4,-1,-4),center.offset(5,4,5)),e->e.isAlive()).isEmpty();
    }
    public static BlockPos prepare(ServerLevel level,ServerPlayer player,BlockPos preferred){
        RealmLanding data=get(level);
        if(data.anchor!=null){
            loadArea(level,data.anchor);
            if(safe(level,player,data.anchor))return data.anchor;
        }
        // Search high above nearby terrain, with a deterministic bounded fallback in adjacent chunks.
        for(int ring=0;ring<=3;ring++)for(int dx=-ring;dx<=ring;dx++)for(int dz=-ring;dz<=ring;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;
            BlockPos column=preferred.offset(dx*16,0,dz*16);
            if(!level.getWorldBorder().isWithinBounds(column))continue;
            loadArea(level,column);
            int top=level.getMinBuildHeight()+8;
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)
                top=Math.max(top,level.getHeight(Heightmap.Types.MOTION_BLOCKING,column.getX()+x,column.getZ()+z)+3);
            int start=Math.min(level.getMaxBuildHeight()-5,Math.max(top,level.getSeaLevel()+8));
            for(int y=start;y>=Math.max(level.getMinBuildHeight()+5,start-48);y--){
                BlockPos center=new BlockPos(column.getX(),y,column.getZ());
                if(!freeDeck(level,player,center))continue;
                for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
                    boolean edge=Math.abs(x)==4||Math.abs(z)==4;
                    boolean lamp=Math.abs(x)==3&&Math.abs(z)==3;
                    level.setBlockAndUpdate(center.offset(x,-1,z),(lamp?Blocks.SEA_LANTERN:edge?Blocks.CRYING_OBSIDIAN:Blocks.POLISHED_DEEPSLATE).defaultBlockState());
                    if(edge)level.setBlockAndUpdate(center.offset(x,0,z),Blocks.GLASS.defaultBlockState());
                }
                if(safe(level,player,center)){
                    data.anchor=center.immutable();data.setDirty();return center;
                }
            }
        }
        return null;
    }
}
